package backend.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {
    private static final String URL = "jdbc:mysql://localhost:3306/securechat?useSSL=false&allowPublicKeyRetrieval=true";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
            backend.util.Logger.info("Successfully connected to MySQL database: " + URL);
            return conn;
        } catch (ClassNotFoundException e) {
            backend.util.Logger.error("MySQL Driver not found", e);
            throw new SQLException("MySQL Driver not found", e);
        } catch (SQLException e) {
            backend.util.Logger.error("Failed to connect to MySQL database", e);
            throw e;
        }
    }

    // Helper to execute schema (useful for initialization)
    public static void initializeDatabase(String sqlContent) throws SQLException {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            String[] queries = sqlContent.split(";");
            for (String query : queries) {
                if (!query.trim().isEmpty()) {
                    stmt.execute(query);
                }
            }
        }
    }
}
