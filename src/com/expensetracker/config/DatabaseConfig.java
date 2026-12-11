package com.expensetracker.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Provides JDBC connections using config/db.properties or environment variable overrides.
 */
public final class DatabaseConfig {
    private static final String DEFAULT_PROPERTIES_PATH = "config/db.properties";
    private static final Properties PROPERTIES = new Properties();

    static {
        try (FileInputStream fis = new FileInputStream(DEFAULT_PROPERTIES_PATH)) {
            PROPERTIES.load(fis);
        } catch (IOException e) {
            System.err.println("Warning: Could not load " + DEFAULT_PROPERTIES_PATH + ", falling back to environment variables.");
        }
    }

    private DatabaseConfig() {}

    public static Connection getConnection() throws SQLException {
        String url = resolve("DB_URL", "db.url");
        String user = resolve("DB_USER", "db.user");
        String password = resolve("DB_PASSWORD", "db.password");
        return DriverManager.getConnection(url, user, password);
    }

    private static String resolve(String envKey, String propKey) {
        String envVal = System.getenv(envKey);
        if (envVal != null && !envVal.isBlank()) {
            return envVal;
        }
        String propVal = PROPERTIES.getProperty(propKey);
        if (propVal == null || propVal.isBlank()) {
            throw new IllegalStateException("Missing database configuration for " + propKey);
        }
        return propVal;
    }
}
