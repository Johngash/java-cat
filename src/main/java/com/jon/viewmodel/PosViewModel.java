package com.jon.viewmodel;

import com.jon.dao.InsufficientStockException;
import com.jon.dao.ProductDao;
import com.jon.dao.SaleDao;
import com.jon.dao.jdbc.ProductDaoJdbc;
import com.jon.dao.jdbc.SaleDaoJdbc;
import com.jon.model.Product;
import com.jon.model.Receipt;
import com.jon.model.Sale;
import com.jon.model.SaleItem;
import com.jon.model.User;
import com.jon.payment.Payment;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * MVVM ViewModel for the JavaFX POS screen holding observable product and cart state.
 * Contains no SQL; delegates persistence to {@link ProductDao} and {@link SaleDao}.
 */
public class PosViewModel {
    private final ProductDao productDao;
    private final SaleDao saleDao;

    private final ObservableList<Product> products = FXCollections.observableArrayList();
    private final ObservableList<SaleItem> cartItems = FXCollections.observableArrayList();
    private final ReadOnlyDoubleWrapper total = new ReadOnlyDoubleWrapper(0.0);

    public PosViewModel() {
        this(new ProductDaoJdbc(), new SaleDaoJdbc());
    }

    public PosViewModel(ProductDao productDao, SaleDao saleDao) {
        this.productDao = productDao;
        this.saleDao = saleDao;
        this.cartItems.addListener((ListChangeListener<SaleItem>) change -> recalculateTotal());
    }

    public ObservableList<Product> getProducts() {
        return products;
    }

    public ObservableList<SaleItem> getCartItems() {
        return cartItems;
    }

    public double getTotal() {
        return total.get();
    }

    public ReadOnlyDoubleProperty totalProperty() {
        return total.getReadOnlyProperty();
    }

    /**
     * Fetches products matching {@code query} from the DAO (safe to invoke from a background thread).
     */
    public List<Product> fetchProducts(String query) throws SQLException {
        return (query == null || query.isBlank()) ? productDao.findAll() : productDao.search(query);
    }

    /**
     * Replaces the observable product list on the JavaFX Application Thread.
     */
    public void setProducts(List<Product> updated) {
        products.setAll(updated != null ? updated : List.of());
    }

    /**
     * Returns the quantity of {@code productId} currently in the cart.
     */
    public int getQuantityInCart(int productId) {
        for (SaleItem item : cartItems) {
            if (item.getProductId() == productId) {
                return item.getQuantity();
            }
        }
        return 0;
    }

    /**
     * Adds {@code quantity} units of {@code product} to the cart after validating against stock.
     */
    public void addToCart(Product product, int quantity) {
        if (product == null) {
            throw new IllegalArgumentException("Select a product first.");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be a positive whole number.");
        }
        int alreadyInCart = getQuantityInCart(product.getProductId());
        if (alreadyInCart + quantity > product.getStock()) {
            throw new IllegalArgumentException("Requested quantity (" + (alreadyInCart + quantity)
                    + ") exceeds available stock (" + product.getStock() + ").");
        }

        for (int i = 0; i < cartItems.size(); i++) {
            SaleItem existing = cartItems.get(i);
            if (existing.getProductId() == product.getProductId()) {
                int newQty = existing.getQuantity() + quantity;
                SaleItem updated = new SaleItem(
                        product.getProductId(),
                        product.getName(),
                        product.getUnitPrice(),
                        newQty
                );
                cartItems.set(i, updated);
                return;
            }
        }

        cartItems.add(new SaleItem(
                product.getProductId(),
                product.getName(),
                product.getUnitPrice(),
                quantity
        ));
    }

    public void removeFromCart(SaleItem item) {
        if (item != null) {
            cartItems.remove(item);
        }
    }

    public void clearCart() {
        cartItems.clear();
    }

    /**
     * Executes payment validation and transactional sale persistence.
     * Intended to be called from a background {@link javafx.concurrent.Task}.
     *
     * @param cashier authenticated user performing the sale
     * @param payment configured {@link Payment} strategy
     * @return generated immutable {@link Receipt}
     * @throws SQLException               if a database error occurs
     * @throws InsufficientStockException if database stock is below requested quantity
     */
    public Receipt checkout(User cashier, Payment payment) throws SQLException, InsufficientStockException {
        if (cashier == null) {
            throw new IllegalStateException("No authenticated user.");
        }
        if (cartItems.isEmpty()) {
            throw new IllegalStateException("Cart is empty.");
        }
        if (payment == null) {
            throw new IllegalArgumentException("Payment method is required.");
        }

        List<SaleItem> itemsSnapshot = new ArrayList<>();
        for (SaleItem item : cartItems) {
            itemsSnapshot.add(new SaleItem(
                    item.getProductId(),
                    item.getProductName(),
                    item.getUnitPrice(),
                    item.getQuantity()
            ));
        }

        double saleTotal = itemsSnapshot.stream().mapToDouble(SaleItem::getLineTotal).sum();
        LocalDateTime saleTime = LocalDateTime.now();

        // Validate payment before opening a DB transaction.
        payment.withSaleDetails(0, saleTime, cashier.getUsername(), itemsSnapshot);
        payment.process(saleTotal);

        Sale sale = new Sale(
                cashier.getUserId(),
                saleTime,
                payment.getPaymentMethod(),
                payment.getMpesaCode(),
                saleTotal,
                itemsSnapshot
        );
        int saleId = saleDao.saveSale(sale);

        payment.withSaleDetails(saleId, saleTime, cashier.getUsername(), itemsSnapshot);
        return payment.process(saleTotal);
    }

    private void recalculateTotal() {
        double sum = 0.0;
        for (SaleItem item : cartItems) {
            sum += item.getLineTotal();
        }
        total.set(sum);
    }
}
