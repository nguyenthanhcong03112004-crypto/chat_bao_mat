package backend.controller;

import backend.db.DatabaseManager;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StatsController {

    public Map<String, Integer> getDashboardStats() {
        Map<String, Integer> stats = new HashMap<>();
        try (Connection conn = DatabaseManager.getConnection()) {
            // Total Users
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM users")) {
                if (rs.next()) stats.put("totalUsers", rs.getInt(1));
            }

            // Online Users
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM users WHERE status = 'online'")) {
                if (rs.next()) stats.put("onlineUsers", rs.getInt(1));
            }

            // Messages Today
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM messages WHERE DATE(sent_at) = CURDATE()")) {
                if (rs.next()) stats.put("messagesToday", rs.getInt(1));
            }
            
            // Total Items in Shop
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM shop_items")) {
                if (rs.next()) stats.put("totalItems", rs.getInt(1));
            }

            // Total Groups
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM groups_")) {
                if (rs.next()) stats.put("totalGroups", rs.getInt(1));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return stats;
    }

    public Map<String, Object> getShopStats() {
        Map<String, Object> stats = new HashMap<>();
        try (Connection conn = DatabaseManager.getConnection()) {
            // Total Revenue
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT SUM(price) FROM shop_items JOIN user_items ON shop_items.id = user_items.item_id")) {
                if (rs.next()) stats.put("totalRevenue", rs.getDouble(1));
            }

            // Orders Today
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM user_items WHERE DATE(purchased_at) = CURDATE()")) {
                if (rs.next()) stats.put("todayOrders", rs.getInt(1));
            }
            
            // Inventory Count
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM shop_items WHERE is_active = 1")) {
                if (rs.next()) stats.put("inventoryCount", rs.getInt(1));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return stats;
    }

    public List<Map<String, Object>> getTransactionHistory() {
        List<Map<String, Object>> history = new ArrayList<>();
        String sql = "SELECT u.username, s.name as item_name, s.price, ui.purchased_at " +
                     "FROM user_items ui " +
                     "JOIN users u ON ui.user_id = u.id " +
                     "JOIN shop_items s ON ui.item_id = s.id " +
                     "ORDER BY ui.purchased_at DESC LIMIT 10";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("user", rs.getString("username"));
                row.put("item", rs.getString("item_name"));
                row.put("price", rs.getInt("price"));
                row.put("time", rs.getTimestamp("purchased_at"));
                history.add(row);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return history;
    }

    /** Returns messages sent per day for the last 7 days: Map<"YYYY-MM-DD", count> */
    public Map<String, Integer> getWeeklyMessageCounts() {
        Map<String, Integer> result = new java.util.LinkedHashMap<>();
        String sql = "SELECT DATE(sent_at) AS day, COUNT(*) AS cnt " +
                     "FROM messages WHERE sent_at >= CURDATE() - INTERVAL 6 DAY " +
                     "GROUP BY DATE(sent_at) ORDER BY day ASC";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) result.put(rs.getString("day"), rs.getInt("cnt"));
        } catch (SQLException e) { e.printStackTrace(); }
        return result;
    }

    /** Returns [onlineCount, offlineCount] */
    public int[] getOnlineOfflineRatio() {
        int[] counts = {0, 0};
        try (Connection conn = DatabaseManager.getConnection()) {
            try (Statement s = conn.createStatement();
                 ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM users WHERE status='online'")) {
                if (rs.next()) counts[0] = rs.getInt(1);
            }
            try (Statement s = conn.createStatement();
                 ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM users WHERE status<>'online'")) {
                if (rs.next()) counts[1] = rs.getInt(1);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return counts;
    }

    /**
     * Returns a 7x24 matrix [day-of-week 0-6][hour 0-23].
     * 0=Sunday (MySQL DAYOFWEEK()-1).
     */
    public int[][] getHourlyActivityHeatmap() {
        int[][] heat = new int[7][24];
        String sql = "SELECT DAYOFWEEK(sent_at)-1 AS dow, HOUR(sent_at) AS hr, COUNT(*) AS cnt " +
                     "FROM messages WHERE sent_at >= CURDATE() - INTERVAL 30 DAY " +
                     "GROUP BY dow, hr";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                int dow = rs.getInt("dow");
                int hr  = rs.getInt("hr");
                if (dow >= 0 && dow < 7 && hr >= 0 && hr < 24)
                    heat[dow][hr] = rs.getInt("cnt");
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return heat;
    }
    public List<Map<String, Object>> getRecentLogs() {
        List<Map<String, Object>> logs = new ArrayList<>();
        String sql = "SELECT l.*, u.username FROM system_logs l " +
                     "LEFT JOIN users u ON l.user_id = u.id " +
                     "ORDER BY l.created_at DESC LIMIT 15";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> log = new HashMap<>();
                log.put("id", rs.getInt("id"));
                log.put("user", rs.getString("username") != null ? rs.getString("username") : "System");
                log.put("action", rs.getString("action"));
                log.put("details", rs.getString("details"));
                log.put("time", rs.getTimestamp("created_at"));
                logs.add(log);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return logs;
    }
}
