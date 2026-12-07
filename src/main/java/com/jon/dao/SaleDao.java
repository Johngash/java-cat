package com.jon.dao;

import com.jon.model.Sale;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Data access operations for {@link Sale} transactions and reporting.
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

    List<Sale> findByDate(LocalDate date) throws SQLException;

    double getDailyTotal(LocalDate date) throws SQLException;
}
