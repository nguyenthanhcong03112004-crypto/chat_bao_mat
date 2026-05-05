package backend.repository;

import backend.db.DatabaseManager;
import backend.model.ShopItem;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ShopRepository {

    public boolean save(ShopItem item) throws SQLException {
        String sql = "INSERT INTO shop_items (name, price, icon, category, is_active) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, item.getName());
            pstmt.setInt(2, item.getPrice());
            pstmt.setString(3, item.getIcon());
            pstmt.setString(4, item.getCategory());
            pstmt.setBoolean(5, item.isActive());
            
            int affectedRows = pstmt.executeUpdate();
            if (affectedRows == 0) return false;

            try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    item.setId(generatedKeys.getInt(1));
                }
            }
            backend.util.Logger.info("Shop item saved: " + item.getName() + " (ID: " + item.getId() + ")");
            return true;
        } catch (SQLException e) {
            backend.util.Logger.error("Error saving shop item: " + item.getName(), e);
            throw e;
        }
    }

    public List<ShopItem> findAll() throws SQLException {
        List<ShopItem> items = new ArrayList<>();
        String sql = "SELECT * FROM shop_items";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                items.add(mapResultSetToShopItem(rs));
            }
        }
        return items;
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM shop_items WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            boolean success = pstmt.executeUpdate() > 0;
            if (success) {
                backend.util.Logger.info("Shop item deleted: ID " + id);
            }
            return success;
        } catch (SQLException e) {
            backend.util.Logger.error("Error deleting shop item: ID " + id, e);
            throw e;
        }
    }

    public boolean update(ShopItem item) throws SQLException {
        String sql = "UPDATE shop_items SET name = ?, price = ?, icon = ?, category = ?, is_active = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, item.getName());
            pstmt.setInt(2, item.getPrice());
            pstmt.setString(3, item.getIcon());
            pstmt.setString(4, item.getCategory());
            pstmt.setBoolean(5, item.isActive());
            pstmt.setInt(6, item.getId());
            boolean success = pstmt.executeUpdate() > 0;
            if (success) {
                backend.util.Logger.info("Shop item updated: " + item.getName());
            }
            return success;
        } catch (SQLException e) {
            backend.util.Logger.error("Error updating shop item: " + item.getName(), e);
            throw e;
        }
    }

    private ShopItem mapResultSetToShopItem(ResultSet rs) throws SQLException {
        ShopItem item = new ShopItem();
        item.setId(rs.getInt("id"));
        item.setName(rs.getString("name"));
        item.setPrice(rs.getInt("price"));
        item.setIcon(rs.getString("icon"));
        item.setCategory(rs.getString("category"));
        item.setActive(rs.getBoolean("is_active"));
        return item;
    }
}
