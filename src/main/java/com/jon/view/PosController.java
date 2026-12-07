package com.jon.view;

import com.jon.model.Product;
import com.jon.model.Receipt;
import com.jon.model.SaleItem;
import com.jon.model.User;
import com.jon.payment.CashPayment;
import com.jon.payment.MpesaPayment;
import com.jon.payment.Payment;
import com.jon.viewmodel.PosViewModel;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;

import java.util.List;

/**
 * Controller for the POS selling screen. Contains no SQL and binds UI state to {@link PosViewModel}.
 */
public class PosController {
    private static final String INVALID_CLASS = "invalid-input";

    @FXML
    private TextField searchField;
    @FXML
    private ProgressIndicator searchProgress;
    @FXML
    private TableView<Product> productTable;
    @FXML
    private TableColumn<Product, Number> prodIdCol;
    @FXML
    private TableColumn<Product, String> prodNameCol;
    @FXML
    private TableColumn<Product, String> prodCategoryCol;
    @FXML
    private TableColumn<Product, String> prodPriceCol;
    @FXML
    private TableColumn<Product, Number> prodStockCol;

    @FXML
    private TextField quantityField;
    @FXML
    private Label cartErrorLabel;

    @FXML
    private TableView<SaleItem> cartTable;
    @FXML
    private TableColumn<SaleItem, String> cartProductCol;
    @FXML
    private TableColumn<SaleItem, String> cartPriceCol;
    @FXML
    private TableColumn<SaleItem, Number> cartQtyCol;
    @FXML
    private TableColumn<SaleItem, String> cartLineTotalCol;

    @FXML
    private Label totalLabel;
    @FXML
    private ToggleGroup paymentMethodGroup;
    @FXML
    private RadioButton cashRadio;
    @FXML
    private RadioButton mpesaRadio;
    @FXML
    private HBox cashInputBox;
    @FXML
    private TextField cashTenderedField;
    @FXML
    private HBox mpesaInputBox;
    @FXML
    private TextField mpesaCodeField;
    @FXML
    private ProgressIndicator checkoutProgress;
    @FXML
    private Button checkoutButton;

    private final PosViewModel viewModel = new PosViewModel();
    private final BooleanProperty checkoutBusy = new SimpleBooleanProperty(false);
    private User currentUser;

    @FXML
    public void initialize() {
        setupProductTable();
        setupCartTable();
        setupBindings();
        refreshProducts();
    }

    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;
    }

    private void setupProductTable() {
        prodIdCol.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getProductId()));
        prodNameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        prodCategoryCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCategory()));
        prodPriceCol.setCellValueFactory(d -> new SimpleStringProperty(
                String.format("KES %,.2f", d.getValue().getUnitPrice())));
        prodStockCol.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getStock()));
        productTable.setItems(viewModel.getProducts());
    }

    private void setupCartTable() {
        cartProductCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getProductName()));
        cartPriceCol.setCellValueFactory(d -> new SimpleStringProperty(
                String.format("KES %,.2f", d.getValue().getUnitPrice())));
        cartQtyCol.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantity()));
        cartLineTotalCol.setCellValueFactory(d -> new SimpleStringProperty(
                String.format("KES %,.2f", d.getValue().getLineTotal())));
        cartTable.setItems(viewModel.getCartItems());
    }

    private void setupBindings() {
        totalLabel.textProperty().bind(Bindings.createStringBinding(
                () -> String.format("KES %,.2f", viewModel.getTotal()),
                viewModel.totalProperty()
        ));

        checkoutButton.disableProperty().bind(
                Bindings.isEmpty(viewModel.getCartItems()).or(checkoutBusy)
        );

        paymentMethodGroup.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            boolean isCash = newToggle == cashRadio;
            cashInputBox.setVisible(isCash);
            cashInputBox.setManaged(isCash);
            mpesaInputBox.setVisible(!isCash);
            mpesaInputBox.setManaged(!isCash);
            clearValidationStyle(cashTenderedField);
            clearValidationStyle(mpesaCodeField);
            cartErrorLabel.setText("");
        });

        quantityField.textProperty().addListener((obs, o, n) -> validateQuantityLive());
        productTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> validateQuantityLive());
        cashTenderedField.textProperty().addListener((obs, o, n) -> clearValidationStyle(cashTenderedField));
        mpesaCodeField.textProperty().addListener((obs, o, n) -> clearValidationStyle(mpesaCodeField));
    }

    private void validateQuantityLive() {
        String raw = quantityField.getText() != null ? quantityField.getText().trim() : "";
        int qty;
        try {
            qty = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            if (!quantityField.getStyleClass().contains(INVALID_CLASS)) {
                quantityField.getStyleClass().add(INVALID_CLASS);
            }
            return;
        }
        if (qty <= 0) {
            if (!quantityField.getStyleClass().contains(INVALID_CLASS)) {
                quantityField.getStyleClass().add(INVALID_CLASS);
            }
            return;
        }
        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            int inCart = viewModel.getQuantityInCart(selected.getProductId());
            if (qty + inCart > selected.getStock()) {
                if (!quantityField.getStyleClass().contains(INVALID_CLASS)) {
                    quantityField.getStyleClass().add(INVALID_CLASS);
                }
                return;
            }
        }
        clearValidationStyle(quantityField);
    }

    @FXML
    private void handleSearch() {
        loadProductsAsync(searchField.getText());
    }

    @FXML
    private void handleRefresh() {
        searchField.clear();
        loadProductsAsync("");
    }

    /**
     * Reloads the product list from the database in the background.
     */
    public void refreshProducts() {
        loadProductsAsync(searchField != null ? searchField.getText() : "");
    }

    private void loadProductsAsync(String query) {
        setSearchBusy(true);
        Task<List<Product>> task = new Task<>() {
            @Override
            protected List<Product> call() throws Exception {
                return viewModel.fetchProducts(query);
            }
        };
        task.setOnSucceeded(e -> {
            setSearchBusy(false);
            viewModel.setProducts(task.getValue());
            validateQuantityLive();
        });
        task.setOnFailed(e -> {
            setSearchBusy(false);
            showErrorAlert("Database Error", "Could not load products", task.getException());
        });

        Thread worker = new Thread(task, "load-products-thread");
        worker.setDaemon(true);
        worker.start();
    }

    private void setSearchBusy(boolean busy) {
        if (searchProgress != null) {
            searchProgress.setVisible(busy);
            searchProgress.setManaged(busy);
        }
    }

    @FXML
    private void handleAddToCart() {
        clearValidationStyle(quantityField);
        cartErrorLabel.setText("");

        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            cartErrorLabel.setText("Select a product from the table first.");
            return;
        }

        String rawQty = quantityField.getText() != null ? quantityField.getText().trim() : "";
        int qty;
        try {
            qty = Integer.parseInt(rawQty);
        } catch (NumberFormatException e) {
            markInvalid(quantityField, "Quantity must be a positive whole number.");
            return;
        }

        if (qty <= 0) {
            markInvalid(quantityField, "Quantity must be greater than zero.");
            return;
        }

        try {
            viewModel.addToCart(selected, qty);
            quantityField.setText("1");
        } catch (IllegalArgumentException e) {
            markInvalid(quantityField, e.getMessage());
        }
    }

    @FXML
    private void handleRemoveItem() {
        SaleItem selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            viewModel.removeFromCart(selected);
        }
    }

    @FXML
    private void handleClearCart() {
        viewModel.clearCart();
        cartErrorLabel.setText("");
    }

    @FXML
    private void handleCheckout() {
        cartErrorLabel.setText("");
        clearValidationStyle(cashTenderedField);
        clearValidationStyle(mpesaCodeField);

        Payment payment;
        try {
            if (cashRadio.isSelected()) {
                double tendered = parsePositiveAmount(cashTenderedField.getText());
                payment = new CashPayment(tendered);
                // Validate sufficiency before starting transaction.
                payment.process(viewModel.getTotal());
            } else {
                payment = new MpesaPayment(mpesaCodeField.getText());
            }
        } catch (IllegalArgumentException e) {
            if (cashRadio.isSelected()) {
                markInvalid(cashTenderedField, e.getMessage());
            } else {
                markInvalid(mpesaCodeField, e.getMessage());
            }
            return;
        }

        setCheckoutBusy(true);
        Task<Receipt> checkoutTask = new Task<>() {
            @Override
            protected Receipt call() throws Exception {
                return viewModel.checkout(currentUser, payment);
            }
        };

        checkoutTask.setOnSucceeded(e -> {
            setCheckoutBusy(false);
            Receipt receipt = checkoutTask.getValue();
            viewModel.clearCart();
            cashTenderedField.clear();
            mpesaCodeField.clear();
            refreshProducts();
            showReceiptDialog(receipt);
        });

        checkoutTask.setOnFailed(e -> {
            setCheckoutBusy(false);
            refreshProducts();
            showErrorAlert("Checkout Failed", "Sale was not completed (transaction rolled back)",
                    checkoutTask.getException());
        });

        Thread worker = new Thread(checkoutTask, "checkout-task-thread");
        worker.setDaemon(true);
        worker.start();
    }

    private double parsePositiveAmount(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Enter cash amount tendered.");
        }
        try {
            double value = Double.parseDouble(raw.trim());
            if (value <= 0) {
                throw new IllegalArgumentException("Cash amount must be positive.");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter a valid numeric cash amount.");
        }
    }

    private void setCheckoutBusy(boolean busy) {
        checkoutBusy.set(busy);
        checkoutProgress.setVisible(busy);
        checkoutProgress.setManaged(busy);
    }

    private void markInvalid(TextField field, String message) {
        if (!field.getStyleClass().contains(INVALID_CLASS)) {
            field.getStyleClass().add(INVALID_CLASS);
        }
        cartErrorLabel.setText(message);
    }

    private void clearValidationStyle(TextField field) {
        field.getStyleClass().remove(INVALID_CLASS);
    }

    private void showReceiptDialog(Receipt receipt) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Sale Complete");
        alert.setHeaderText("Receipt #" + receipt.getSaleId());

        TextArea area = new TextArea(receipt.formatText());
        area.setEditable(false);
        area.setStyle("-fx-font-family: 'Monospaced'; -fx-font-size: 12px;");
        area.setPrefWidth(420);
        area.setPrefHeight(280);
        alert.getDialogPane().setContent(area);
        alert.showAndWait();
    }

    private void showErrorAlert(String title, String header, Throwable ex) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(ex != null && ex.getMessage() != null ? ex.getMessage() : "Unknown error");
        alert.showAndWait();
    }
}
