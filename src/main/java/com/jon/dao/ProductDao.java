package com.jon.dao;

import com.jon.model.Product;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Data access operations for {@link Product} inventory items.
 */
public interface ProductDao {

    /**
     * Retrieves all products ordered by name.
     *
     * @return list of all products
     * @throws SQLException if a database access error occurs
     */
    List<Product> findAll() throws SQLException;

    /**
     * Searches products whose name or category matches {@code query} (case-insensitive).
     *
     * @param query search text; blank returns all products
     * @return matching products ordered by name
     * @throws SQLException if a database access error occurs
     */
    List<Product> search(String query) throws SQLException;

    /**
     * Finds a product by primary key.
     *
     * @param productId the product ID
     * @return an {@link Optional} containing the product if found
     * @throws SQLException if a database access error occurs
     */
    Optional<Product> findById(int productId) throws SQLException;

    /**
     * Retrieves all products whose stock is at or below their reorder level.
     *
     * @return low-stock products ordered by stock ascending
     * @throws SQLException if a database access error occurs
     */
    List<Product> findLowStock() throws SQLException;

    /**
     * Inserts a new product and populates its generated {@code productId}.
     *
     * @param product the product to insert
     * @return generated {@code product_id}
     * @throws SQLException if a database access error occurs
     */
    int insert(Product product) throws SQLException;

    /**
     * Updates an existing product's details, price, stock, and reorder level.
     *
     * @param product the product with updated values
     * @return {@code true} if the product existed and was updated
     * @throws SQLException if a database access error occurs
     */
    boolean update(Product product) throws SQLException;

    /**
     * Updates only the unit price of a product (used during head-office price sync).
     *
     * @param productId target product ID
     * @param newPrice  new unit price in KES
     * @return {@code true} if a row was updated
     * @throws SQLException if a database access error occurs
     */
    boolean updatePrice(int productId, double newPrice) throws SQLException;

    /**
     * Deletes a product by ID.
     *
     * @param productId target product ID
     * @return {@code true} if the product was deleted
     * @throws SQLException if a database access error occurs
     */
    boolean delete(int productId) throws SQLException;
}
