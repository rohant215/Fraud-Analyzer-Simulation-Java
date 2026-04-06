package com.fraudanalyzer.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Singleton class for managing MySQL database connection.
 * Uses JDBC to connect to the fraud_analyzer database.
 */
public class DBConnection {

    private static final String URL      = "jdbc:mysql://localhost:3306/fraud_analyzer";
    private static final String USER     = "root";
    private static final String PASSWORD = "root123"; // Change to your MySQL password

    private static Connection connection = null;

    // Private constructor - prevent instantiation
    private DBConnection() {}

    /**
     * Returns a single shared Connection instance (Singleton pattern).
     */
    public static Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                connection = DriverManager.getConnection(URL, USER, PASSWORD);
                System.out.println("[DB] Connected to MySQL successfully.");
            } catch (ClassNotFoundException e) {
                System.err.println("[DB] MySQL Driver not found: " + e.getMessage());
                throw new SQLException("Driver not found", e);
            }
        }
        return connection;
    }

    public static void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("[DB] Connection closed.");
            }
        } catch (SQLException e) {
            System.err.println("[DB] Error closing connection: " + e.getMessage());
        }
    }
}
