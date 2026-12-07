package com.jon.dao;

import com.jon.model.Product;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Data access operations for {@link Product} inventory items.
 */
public interface ProductDao {

    List<Product> findAll() throws SQLException;

    List<Product> search(String query) throws SQLException;

    Optional<Product> findById(int productId) throws SQLException;

    List<Product> findLowStock() throws SQLException;

    int insert(Product product) throws SQLException;

    boolean update(Product product) throws SQLException;

    boolean updatePrice(int productId, double newPrice) throws SQLException;

    boolean delete(int productId) throws SQLException;
}
