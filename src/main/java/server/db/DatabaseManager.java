package server.db;

import server.util.AppLogger;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Manages MySQL database connection.
 * Uses JDBC to connect to the issue_tracker database.
 */
public class DatabaseManager {

    private static final String URL      = "jdbc:mysql://localhost:3306/issue_tracker?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    private static final String USER     = "root";
    private static final String PASSWORD = "root1234"; // 

    private static DatabaseManager instance;
    private Connection connection;

    private DatabaseManager() {
        connect();
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    private void connect() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            connection = DriverManager.getConnection(URL, USER, PASSWORD);
            AppLogger.info("Connected to MySQL database successfully");
        } catch (ClassNotFoundException e) {
            AppLogger.error("MySQL JDBC Driver not found: " + e.getMessage());
            throw new RuntimeException("MySQL Driver not found", e);
        } catch (SQLException e) {
            AppLogger.error("Failed to connect to MySQL: " + e.getMessage());
            throw new RuntimeException("Database connection failed", e);
        }
    }

    public synchronized Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                AppLogger.warn("Connection lost, reconnecting...");
                connect();
            }
        } catch (SQLException e) {
            connect();
        }
        return connection;
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                AppLogger.info("Database connection closed");
            }
        } catch (SQLException e) {
            AppLogger.error("Error closing connection: " + e.getMessage());
        }
    }
}
