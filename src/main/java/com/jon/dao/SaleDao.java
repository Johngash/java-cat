package com.jon.dao;

import com.jon.model.ProductSalesSummary;
import com.jon.model.Sale;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Data access operations for {@link Sale} transactions and daily reporting.
 */
public interface SaleDao {

    /**
     * Persists a sale, its line items, and stock deductions atomically in a single transaction.
     *
     * @param sale the sale to save
     * @return the generated {@code sale_id}
     * @throws InsufficientStockException if any item exceeds available stock (triggers rollback)
     * @throws SQLException               if a database error occurs (triggers rollback)
     */
    int saveSale(Sale sale) throws SQLException, InsufficientStockException;

    /**
     * Retrieves all sales recorded on {@code date}, including their line items.
     *
     * @param date target calendar date
     * @return list of sales on {@code date}
     * @throws SQLException if a database access error occurs
     */
    List<Sale> findByDate(LocalDate date) throws SQLException;

    /**
     * Aggregates quantity sold and total sales amount per product for {@code date}.
     *
     * @param date target calendar date
     * @return list of per-product sales summaries for {@code date}
     * @throws SQLException if a database access error occurs
     */
    List<ProductSalesSummary> findProductSalesByDate(LocalDate date) throws SQLException;

    /**
     * Computes the total sales revenue for {@code date}.
     *
     * @param date target calendar date
     * @return sum of sale totals on {@code date}, or {@code 0.0} if none
     * @throws SQLException if a database access error occurs
     */
    double getDailyTotal(LocalDate date) throws SQLException;
}
