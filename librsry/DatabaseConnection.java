package com.library.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * DatabaseConnection — Singleton class for managing the MySQL JDBC connection.
 *
 * WHY SINGLETON?
 * A database connection is expensive to create. Using a singleton ensures only
 * ONE connection object is created and reused throughout the app's lifecycle.
 * This prevents resource exhaustion and improves performance.
 *
 * HOW JDBC WORKS:
 * 1. Load the JDBC driver (tells Java how to talk to MySQL)
 * 2. DriverManager.getConnection() opens a TCP connection to MySQL server
 * 3. The returned Connection object is used to create Statements/PreparedStatements
 * 4. PreparedStatements are preferred over raw Statements to prevent SQL Injection
 */
public class DatabaseConnection {

    // ── Connection settings ──────────────────────────────────────────────────
    private static final String URL      = "jdbc:mysql://localhost:3306/smart_library";
    private static final String USER     = "root";      // Change to your MySQL username
    private static final String PASSWORD = "root";      // Change to your MySQL password

    // The single shared connection instance (lazy-initialized)
    private static Connection connection = null;

    // Private constructor — prevents external instantiation
    private DatabaseConnection() {}

    /**
     * Returns the shared Connection, creating it if it doesn't exist yet.
     * Thread-safety note: for production multi-threaded apps, add 'synchronized'.
     */
    public static Connection getConnection() {
        try {
            // If connection is null OR was closed, create a new one
            if (connection == null || connection.isClosed()) {

                // Step 1: Register the MySQL JDBC driver with Java's DriverManager.
                // In modern JDBC (4.0+), this is auto-detected from the classpath,
                // but being explicit makes the code clearer for learning.
                Class.forName("com.mysql.cj.jdbc.Driver");

                // Step 2: Open the connection using URL, username, password
                connection = DriverManager.getConnection(URL, USER, PASSWORD);

                System.out.println("[DB] Connected to MySQL database successfully.");
            }
        } catch (ClassNotFoundException e) {
            // This means the MySQL connector JAR is not on the classpath
            System.err.println("[DB] ERROR: MySQL JDBC Driver not found. Add mysql-connector-j JAR to project.");
            e.printStackTrace();
        } catch (SQLException e) {
            // Wrong URL, wrong credentials, or MySQL server not running
            System.err.println("[DB] ERROR: Cannot connect to database. Check URL/username/password.");
            e.printStackTrace();
        }
        return connection;
    }

    /**
     * Closes the shared connection — call this when the application exits.
     */
    public static void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("[DB] Connection closed.");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
