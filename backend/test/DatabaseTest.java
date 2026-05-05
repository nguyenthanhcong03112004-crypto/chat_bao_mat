package backend.test;

import backend.db.DatabaseManager;
import backend.util.Logger;
import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseTest {
    public static void main(String[] args) {
        Logger.info("Starting database connection test...");
        
        try (Connection conn = DatabaseManager.getConnection()) {
            if (conn != null && !conn.isClosed()) {
                Logger.info("TEST PASSED: Connection established and active.");
                
                try (var stmt = conn.createStatement()) {
                    stmt.executeQuery("SELECT 1");
                    Logger.debug("Simple query 'SELECT 1' executed successfully.");
                }
            } else {
                Logger.debug("TEST FAILED: Connection is null or closed.");
            }
        } catch (SQLException e) {
            Logger.error("TEST FAILED: SQLException during connection test", e);
        }
        Logger.info("Database connection test finished.");
        
        System.out.println("\nRecent Logs in Memory:");
        Logger.getRecentLogs().forEach(System.out::println);
    }
}
