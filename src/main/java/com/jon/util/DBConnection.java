package com.jon.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Provides JDBC database connections configured via {@code db.properties} on the classpath.
 */
public final class DBConnection {

    private static final String PROPERTIES_FILE = "db.properties";
    private static final Properties PROPERTIES = loadProperties();

    private DBConnection() {
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream input = DBConnection.class.getClassLoader().getResourceAsStream(PROPERTIES_FILE)) {
            if (input == null) {
                throw new IllegalStateException("Could not find " + PROPERTIES_FILE + " on classpath");
            }
            props.load(input);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load " + PROPERTIES_FILE, e);
        }
        return props;
    }

    /**
     * Opens and returns a new JDBC {@link Connection} using settings from {@code db.properties}.
     *
     * @return an open JDBC connection
     * @throws SQLException if the configuration is invalid or the database connection fails
     */
    public static Connection getConnection() throws SQLException {
        String url = PROPERTIES.getProperty("db", PROPERTIES.getProperty("url", "")).trim();
        String username = PROPERTIES.getProperty("username", PROPERTIES.getProperty("user", "")).trim();
        String password = PROPERTIES.getProperty("password", "");

        if (url.isEmpty()) {
            throw new SQLException("Missing 'db' (or 'url') property in " + PROPERTIES_FILE);
        }

        return DriverManager.getConnection(url, username, password);
    }
}
