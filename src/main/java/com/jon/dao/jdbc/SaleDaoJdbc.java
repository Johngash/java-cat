package com.jon.dao.jdbc;

import com.jon.dao.InsufficientStockException;
import com.jon.dao.SaleDao;
import com.jon.model.ProductSalesSummary;
import com.jon.model.Sale;
import com.jon.model.SaleItem;
import com.jon.util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * JDBC implementation of {@link SaleDao} with transactional {@link #saveSale(Sale)}.
 */
public class SaleDaoJdbc implements SaleDao {

    @Override
    public int saveSale(Sale sale) throws SQLException, InsufficientStockException {
        validateSale(sale);

        String insertSaleSql =
                "INSERT INTO sales (user_id, sale_time, payment_method, mpesa_code, total) VALUES (?, ?, ?, ?, ?)";
        String lockProductSql =
                "SELECT name, stock FROM products WHERE product_id = ? FOR UPDATE";
        String deductStockSql =
                "UPDATE products SET stock = stock - ? WHERE product_id = ? AND stock >= ?";
        String insertItemSql =
                "INSERT INTO sale_items (sale_id, product_id, quantity, line_total) VALUES (?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            try {
                LocalDateTime saleTime = sale.getSaleTime() != null ? sale.getSaleTime() : LocalDateTime.now();
                sale.setSaleTime(saleTime);
                String mpesaCode = sale.getMpesaCode() != null ? sale.getMpesaCode() : "";

                int saleId;
                try (PreparedStatement saleStmt = conn.prepareStatement(insertSaleSql, Statement.RETURN_GENERATED_KEYS)) {
                    saleStmt.setInt(1, sale.getUserId());
                    saleStmt.setTimestamp(2, Timestamp.valueOf(saleTime));
                    saleStmt.setString(3, sale.getPaymentMethod());
                    saleStmt.setString(4, mpesaCode);
                    saleStmt.setBigDecimal(5, BigDecimal.valueOf(sale.getTotal()));
                    saleStmt.executeUpdate();

                    try (ResultSet keys = saleStmt.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Creating sale failed, no ID obtained.");
                        }
                        saleId = keys.getInt(1);
                        sale.setSaleId(saleId);
                    }
                }

                try (PreparedStatement lockStmt = conn.prepareStatement(lockProductSql);
                     PreparedStatement deductStmt = conn.prepareStatement(deductStockSql);
                     PreparedStatement itemStmt = conn.prepareStatement(insertItemSql)) {

                    for (SaleItem item : sale.getItems()) {
                        if (item.getQuantity() <= 0) {
                            throw new IllegalArgumentException(
                                    "Quantity must be positive for product id " + item.getProductId());
                        }

                        // Lock row and verify stock before deducting and inserting line item.
                        lockStmt.setInt(1, item.getProductId());
                        String productName;
                        int availableStock;
                        try (ResultSet rs = lockStmt.executeQuery()) {
                            if (!rs.next()) {
                                throw new SQLException("Product not found: id=" + item.getProductId());
                            }
                            productName = rs.getString("name");
                            availableStock = rs.getInt("stock");
                        }

                        if (availableStock < item.getQuantity()) {
                            throw new InsufficientStockException(
                                    "Insufficient stock for " + productName
                                            + ": requested " + item.getQuantity()
                                            + ", available " + availableStock);
                        }

                        deductStmt.setInt(1, item.getQuantity());
                        deductStmt.setInt(2, item.getProductId());
                        deductStmt.setInt(3, item.getQuantity());
                        if (deductStmt.executeUpdate() != 1) {
                            throw new InsufficientStockException(
                                    "Insufficient stock for " + productName);
                        }

                        itemStmt.setInt(1, saleId);
                        itemStmt.setInt(2, item.getProductId());
                        itemStmt.setInt(3, item.getQuantity());
                        itemStmt.setBigDecimal(4, BigDecimal.valueOf(item.getLineTotal()));
                        itemStmt.executeUpdate();
                        item.setSaleId(saleId);
                    }
                }

                conn.commit();
                return saleId;
            } catch (InsufficientStockException | SQLException | RuntimeException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                throw e;
            } finally {
                try {
                    conn.setAutoCommit(originalAutoCommit);
                } catch (SQLException ignored) {
                    // Closing connection next; avoid masking primary exception.
                }
            }
        }
    }

    @Override
    public List<Sale> findByDate(LocalDate date) throws SQLException {
        if (date == null) {
            throw new IllegalArgumentException("date must not be null");
        }
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();

        String salesSql = "SELECT s.sale_id, s.user_id, u.username, s.sale_time, s.payment_method, s.mpesa_code, s.total "
                + "FROM sales s "
                + "JOIN users u ON s.user_id = u.user_id "
                + "WHERE s.sale_time >= ? AND s.sale_time < ? "
                + "ORDER BY s.sale_time DESC";

        String itemsSql = "SELECT si.sale_id, si.product_id, p.name, p.unit_price, si.quantity, si.line_total "
                + "FROM sale_items si "
                + "JOIN products p ON si.product_id = p.product_id "
                + "JOIN sales s ON si.sale_id = s.sale_id "
                + "WHERE s.sale_time >= ? AND s.sale_time < ? "
                + "ORDER BY si.sale_id, p.name";

        Map<Integer, Sale> salesById = new LinkedHashMap<>();
        Map<Integer, List<SaleItem>> itemsBySaleId = new LinkedHashMap<>();

        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement stmt = conn.prepareStatement(salesSql)) {
                stmt.setTimestamp(1, Timestamp.valueOf(start));
                stmt.setTimestamp(2, Timestamp.valueOf(end));
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        Sale sale = new Sale(
                                rs.getInt("sale_id"),
                                rs.getInt("user_id"),
                                rs.getTimestamp("sale_time").toLocalDateTime(),
                                rs.getString("payment_method"),
                                rs.getString("mpesa_code"),
                                rs.getBigDecimal("total").doubleValue(),
                                List.of()
                        );
                        sale.setUsername(rs.getString("username"));
                        salesById.put(sale.getSaleId(), sale);
                        itemsBySaleId.put(sale.getSaleId(), new ArrayList<>());
                    }
                }
            }

            if (!salesById.isEmpty()) {
                try (PreparedStatement stmt = conn.prepareStatement(itemsSql)) {
                    stmt.setTimestamp(1, Timestamp.valueOf(start));
                    stmt.setTimestamp(2, Timestamp.valueOf(end));
                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs.next()) {
                            int saleId = rs.getInt("sale_id");
                            List<SaleItem> list = itemsBySaleId.get(saleId);
                            if (list != null) {
                                list.add(new SaleItem(
                                        saleId,
                                        rs.getInt("product_id"),
                                        rs.getString("name"),
                                        rs.getBigDecimal("unit_price").doubleValue(),
                                        rs.getInt("quantity"),
                                        rs.getBigDecimal("line_total").doubleValue()
                                ));
                            }
                        }
                    }
                }
                for (Map.Entry<Integer, Sale> entry : salesById.entrySet()) {
                    entry.getValue().setItems(itemsBySaleId.get(entry.getKey()));
                }
            }
        }

        return new ArrayList<>(salesById.values());
    }

    @Override
    public List<ProductSalesSummary> findProductSalesByDate(LocalDate date) throws SQLException {
        if (date == null) {
            throw new IllegalArgumentException("date must not be null");
        }
        String sql = "SELECT p.product_id, p.name, p.category, "
                + "SUM(si.quantity) AS qty_sold, SUM(si.line_total) AS amount_sold "
                + "FROM sale_items si "
                + "JOIN sales s ON si.sale_id = s.sale_id "
                + "JOIN products p ON si.product_id = p.product_id "
                + "WHERE s.sale_time >= ? AND s.sale_time < ? "
                + "GROUP BY p.product_id, p.name, p.category "
                + "ORDER BY amount_sold DESC, p.name ASC";

        List<ProductSalesSummary> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(date.atStartOfDay()));
            stmt.setTimestamp(2, Timestamp.valueOf(date.plusDays(1).atStartOfDay()));
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    rows.add(new ProductSalesSummary(
                            rs.getInt("product_id"),
                            rs.getString("name"),
                            rs.getString("category"),
                            rs.getInt("qty_sold"),
                            rs.getBigDecimal("amount_sold").doubleValue()
                    ));
                }
            }
        }
        return rows;
    }

    @Override
    public double getDailyTotal(LocalDate date) throws SQLException {
        if (date == null) {
            throw new IllegalArgumentException("date must not be null");
        }
        String sql = "SELECT COALESCE(SUM(total), 0.00) FROM sales WHERE sale_time >= ? AND sale_time < ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(date.atStartOfDay()));
            stmt.setTimestamp(2, Timestamp.valueOf(date.plusDays(1).atStartOfDay()));
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getBigDecimal(1).doubleValue();
                }
            }
        }
        return 0.0;
    }

    private void validateSale(Sale sale) {
        if (sale == null) {
            throw new IllegalArgumentException("sale must not be null");
        }
        if (sale.getUserId() <= 0) {
            throw new IllegalArgumentException("sale userId must be positive");
        }
        if (sale.getItems() == null || sale.getItems().isEmpty()) {
            throw new IllegalArgumentException("sale must contain at least one item");
        }
        String method = sale.getPaymentMethod();
        if (!Sale.METHOD_CASH.equals(method) && !Sale.METHOD_MPESA.equals(method)) {
            throw new IllegalArgumentException("Unsupported payment method: " + method);
        }
    }
}
