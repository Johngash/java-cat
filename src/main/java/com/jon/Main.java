package com.jon;

import com.jon.util.DBConnection;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class Main {
    public static void main(String[] args) {
        System.out.println("Testing database connection via DBConnection...");
        try (Connection conn = DBConnection.getConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            System.out.println("Connected successfully!");
            System.out.println("Database: " + meta.getDatabaseProductName() + " " + meta.getDatabaseProductVersion());
            System.out.println("Catalog: " + conn.getCatalog());

            try (PreparedStatement stmt = conn.prepareStatement("SELECT COUNT(*) FROM products");
                 ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    System.out.println("Products count: " + rs.getInt(1));
                }
            }
        } catch (SQLException e) {
            System.err.println("Database connection failed: " + e.getMessage());
            System.err.println("SQLState: " + e.getSQLState() + ", ErrorCode: " + e.getErrorCode());
            System.exit(1);
        }
    }
}
