package backend.controller;

import backend.db.DatabaseManager;
import backend.model.UserItem;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class InventoryController {

    public List<UserItem> getUserInventory(int userId) {
        List<UserItem> items = new ArrayList<>();
        String sql = "SELECT ui.*, si.name, si.icon, si.category FROM user_items ui " +
                     "JOIN shop_items si ON ui.item_id = si.id WHERE ui.user_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    UserItem ui = new UserItem();
                    ui.setUserId(rs.getInt("user_id"));
                    ui.setItemId(rs.getInt("item_id"));
                    ui.setEquipped(rs.getBoolean("is_equipped"));
                    ui.setPurchasedAt(rs.getTimestamp("purchased_at"));
                    ui.setItemName(rs.getString("name"));
                    ui.setItemIcon(rs.getString("icon"));
                    ui.setItemCategory(rs.getString("category"));
                    items.add(ui);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return items;
    }

    public boolean equipItem(int userId, int itemId) {
        try (Connection conn = DatabaseManager.getConnection()) {
            // Unequip others of same category (optional logic)
            String sql = "UPDATE user_items SET is_equipped = (item_id = ?) WHERE user_id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, itemId);
                pstmt.setInt(2, userId);
                return pstmt.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
