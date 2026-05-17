package com.nexuschat.server.database;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Singleton JDBC connection manager.
 *
 * Configuration is read from environment variables so credentials are never
 * hard-coded. Set these before starting the server:
 *
 *   DB_URL  = jdbc:mysql://localhost:3306/nexuschat?useSSL=false&serverTimezone=UTC
 *   DB_USER = root
 *   DB_PASS = your_password
 *
 * Defaults (localhost / root / empty password) are used when the variables
 * are not set, which is fine for local development.
 */
public class DatabaseManager {

    private static final Logger LOG = LoggerFactory.getLogger(DatabaseManager.class);

    private static final String DB_URL  = System.getenv().getOrDefault(
            "DB_URL", "jdbc:mysql://localhost:3306/nexuschat?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true");
    private static final String DB_USER = System.getenv().getOrDefault("DB_USER", "root");
    private static final String DB_PASS = System.getenv().getOrDefault("DB_PASS", "");  // XAMPP MariaDB has no root password

    private static DatabaseManager instance;
    private Connection connection;

    private DatabaseManager() {}

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) instance = new DatabaseManager();
        return instance;
    }

    /**
     * Returns an open connection, reconnecting automatically if the previous
     * one was closed or timed out.
     */
    public synchronized Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
            LOG.info("Database connection established ({})", DB_URL);
        }
        return connection;
    }

    /** Test the connection without throwing — returns true if reachable. */
    public boolean isAvailable() {
        try {
            getConnection().isValid(2);
            return true;
        } catch (SQLException e) {
            return false;
        }
    }

    public void close() {
        try { if (connection != null && !connection.isClosed()) connection.close(); }
        catch (SQLException ignored) {}
    }
}
