package backend.repository;

import backend.db.DatabaseManager;
import backend.model.Notification;
import backend.util.Logger;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FriendRepository {
    private final NotificationRepository notifRepo = new NotificationRepository();
    private final UserRepository userRepo = new UserRepository();

    public String getFriendStatus(int userId1, int userId2) {
        if (userId1 == userId2) return "self";
        
        int u1 = Math.min(userId1, userId2);
        int u2 = Math.max(userId1, userId2);
        
        String sql = "SELECT status, action_user_id FROM friendships WHERE user_id1 = ? AND user_id2 = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, u1);
            stmt.setInt(2, u2);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String status = rs.getString("status");
                    int actionUser = rs.getInt("action_user_id");
                    
                    if (status.equals("pending")) {
                        return (actionUser == userId1) ? "sent" : "received";
                    }
                    return status; // 'accepted', 'rejected'
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "none";
    }

    public boolean sendFriendRequest(int fromUserId, int toUserId) {
        int u1 = Math.min(fromUserId, toUserId);
        int u2 = Math.max(fromUserId, toUserId);
        
        String sql = "INSERT INTO friendships (user_id1, user_id2, status, action_user_id) " +
                     "VALUES (?, ?, 'pending', ?) " +
                     "ON DUPLICATE KEY UPDATE status = 'pending', action_user_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, u1);
            stmt.setInt(2, u2);
            stmt.setInt(3, fromUserId);
            stmt.setInt(4, fromUserId);
            boolean success = stmt.executeUpdate() > 0;
            if (success) {
                String fromName = userRepo.getUsernameById(fromUserId);
                notifRepo.addNotification(new Notification(toUserId, "FRIEND_REQUEST", fromName + " đã gửi yêu cầu kết bạn."));
                Logger.dbLog(fromUserId, "FRIEND_REQUEST", "Sent request to ID: " + toUserId);
            }
            return success;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean updateFriendStatus(int userId1, int userId2, String status, int actionUserId) {
        int u1 = Math.min(userId1, userId2);
        int u2 = Math.max(userId1, userId2);
        
        String sql = "UPDATE friendships SET status = ?, action_user_id = ? WHERE user_id1 = ? AND user_id2 = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, status);
            stmt.setInt(2, actionUserId);
            stmt.setInt(3, u1);
            stmt.setInt(4, u2);
            boolean success = stmt.executeUpdate() > 0;
            if (success && status.equals("accepted")) {
                int targetId = (u1 == actionUserId) ? u2 : u1;
                String actionName = userRepo.getUsernameById(actionUserId);
                notifRepo.addNotification(new Notification(targetId, "FRIEND_ACCEPT", actionName + " đã chấp nhận lời mời kết bạn."));
                Logger.dbLog(actionUserId, "FRIEND_ACCEPT", "Accepted request from ID: " + targetId);
            }
            return success;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<Map<String, Object>> getFriendsList(int userId) {
        List<Map<String, Object>> friends = new ArrayList<>();
        String sql = "SELECT u.id, u.username, u.email, u.avatar_url " +
                     "FROM users u " +
                     "JOIN friendships f ON (u.id = f.user_id1 OR u.id = f.user_id2) " +
                     "WHERE (f.user_id1 = ? OR f.user_id2 = ?) AND f.status = 'accepted' AND u.id != ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, userId);
            stmt.setInt(3, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> friend = new HashMap<>();
                    friend.put("id", rs.getInt("id"));
                    friend.put("username", rs.getString("username"));
                    friend.put("avatar", rs.getString("avatar_url"));
                    friends.add(friend);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return friends;
    }
    
    public List<Map<String, Object>> getPendingRequests(int userId) {
        List<Map<String, Object>> requests = new ArrayList<>();
        String sql = "SELECT u.id, u.username, u.avatar_url " +
                     "FROM users u " +
                     "JOIN friendships f ON u.id = f.action_user_id " +
                     "WHERE (f.user_id1 = ? OR f.user_id2 = ?) AND f.status = 'pending' AND f.action_user_id != ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, userId);
            stmt.setInt(3, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> req = new HashMap<>();
                    req.put("id", rs.getInt("id"));
                    req.put("username", rs.getString("username"));
                    req.put("avatar", rs.getString("avatar_url"));
                    requests.add(req);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return requests;
    }
    public int getFriendCount(int userId) {
        String sql = "SELECT COUNT(*) FROM friendships WHERE (user_id1 = ? OR user_id2 = ?) AND status = 'accepted'";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public List<Map<String, Object>> getSuggestedFriends(int userId) {
        List<Map<String, Object>> suggested = new ArrayList<>();
        String sql = "SELECT id, username, avatar_url FROM users " +
                     "WHERE id != ? " +
                     "AND id NOT IN (SELECT user_id1 FROM friendships WHERE user_id2 = ? " +
                     "UNION SELECT user_id2 FROM friendships WHERE user_id1 = ?) " +
                     "LIMIT 5";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, userId);
            stmt.setInt(3, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> u = new HashMap<>();
                    u.put("id", rs.getInt("id"));
                    u.put("username", rs.getString("username"));
                    u.put("avatar", rs.getString("avatar_url"));
                    suggested.add(u);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return suggested;
    }
}
