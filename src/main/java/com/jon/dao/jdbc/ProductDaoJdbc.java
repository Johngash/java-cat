package com.jon.dao.jdbc;

import com.jon.dao.ProductDao;
import com.jon.model.Product;
import com.jon.util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link ProductDao} backed by the {@code products} table.
 */
public class ProductDaoJdbc implements ProductDao {

    private static final String BASE_SELECT =
            "SELECT product_id, name, category, unit_price, stock, reorder_level FROM products";

    @Override
    public List<Product> findAll() throws SQLException {
        String sql = BASE_SELECT + " ORDER BY name";
        List<Product> products = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                products.add(mapRow(rs));
            }
        }
        return products;
    }

    @Override
    public List<Product> search(String query) throws SQLException {
        if (query == null || query.isBlank()) {
            return findAll();
        }
        String sql = BASE_SELECT + " WHERE LOWER(name) LIKE ? OR LOWER(category) LIKE ? ORDER BY name";
        String pattern = "%" + query.trim().toLowerCase() + "%";
        List<Product> products = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, pattern);
            stmt.setString(2, pattern);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    products.add(mapRow(rs));
                }
            }
        }
        return products;
    }

    @Override
    public Optional<Product> findById(int productId) throws SQLException {
        String sql = BASE_SELECT + " WHERE product_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Product> findLowStock() throws SQLException {
        String sql = BASE_SELECT + " WHERE stock <= reorder_level ORDER BY stock ASC, name ASC";
        List<Product> products = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                products.add(mapRow(rs));
            }
        }
        return products;
    }

    @Override
    public int insert(Product product) throws SQLException {
        String sql = "INSERT INTO products (name, category, unit_price, stock, reorder_level) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindProductFields(stmt, product);
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    product.setProductId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Creating product failed, no ID obtained.");
    }

    @Override
    public boolean update(Product product) throws SQLException {
        String sql = "UPDATE products SET name = ?, category = ?, unit_price = ?, stock = ?, reorder_level = ? "
                + "WHERE product_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            bindProductFields(stmt, product);
            stmt.setInt(6, product.getProductId());
            return stmt.executeUpdate() > 0;
        }
    }

    @Override
    public boolean updatePrice(int productId, double newPrice) throws SQLException {
        String sql = "UPDATE products SET unit_price = ? WHERE product_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setBigDecimal(1, BigDecimal.valueOf(newPrice));
            stmt.setInt(2, productId);
            return stmt.executeUpdate() > 0;
        }
    }

    @Override
    public boolean delete(int productId) throws SQLException {
        String sql = "DELETE FROM products WHERE product_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            return stmt.executeUpdate() > 0;
        }
    }

    private void bindProductFields(PreparedStatement stmt, Product product) throws SQLException {
        stmt.setString(1, product.getName().trim());
        stmt.setString(2, product.getCategory().trim());
        stmt.setBigDecimal(3, BigDecimal.valueOf(product.getUnitPrice()));
        stmt.setInt(4, product.getStock());
        stmt.setInt(5, product.getReorderLevel());
    }

    private Product mapRow(ResultSet rs) throws SQLException {
        return new Product(
                rs.getInt("product_id"),
                rs.getString("name"),
                rs.getString("category"),
                rs.getBigDecimal("unit_price").doubleValue(),
                rs.getInt("stock"),
                rs.getInt("reorder_level")
        );
    }
}
