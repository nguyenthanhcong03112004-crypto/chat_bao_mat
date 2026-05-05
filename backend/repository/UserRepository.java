package backend.repository;

import backend.db.DatabaseManager;
import backend.model.User;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserRepository {

    public boolean save(User user) throws SQLException {
        String sql = "INSERT INTO users (username, email, password_hash, public_key, encrypted_private_key, role, status, avatar_path, avatar_url, cover_url, bio, coins, birth_date, phone_number, google_id) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, user.getUsername());
            pstmt.setString(2, user.getEmail());
            pstmt.setString(3, user.getPasswordHash());
            pstmt.setString(4, user.getPublicKey());
            pstmt.setString(5, user.getEncryptedPrivateKey());
            pstmt.setString(6, user.getRole() != null ? user.getRole() : "client");
            pstmt.setString(7, user.getStatus() != null ? user.getStatus() : "offline");
            pstmt.setString(8, user.getAvatarPath());
            pstmt.setString(9, user.getAvatarUrl());
            pstmt.setString(10, user.getCoverUrl());
            pstmt.setString(11, user.getBio());
            pstmt.setInt(12, user.getCoins());
            pstmt.setString(13, user.getBirthDate());
            pstmt.setString(14, user.getPhoneNumber());
            pstmt.setString(15, user.getGoogleId());
            
            int affectedRows = pstmt.executeUpdate();
            if (affectedRows == 0) {
                backend.util.Logger.debug("No user saved: " + user.getEmail());
                return false;
            }

            try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    user.setId(generatedKeys.getInt(1));
                }
            }
            backend.util.Logger.info("User saved successfully: " + user.getEmail() + " (ID: " + user.getId() + ")");
            return true;
        } catch (SQLException e) {
            backend.util.Logger.error("Error saving user: " + user.getEmail(), e);
            throw e;
        }
    }

    public User findByEmail(String email) throws SQLException {
        String sql = "SELECT * FROM users WHERE email = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, email);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }
        }
        return null;
    }

    public User findByUsername(String username) throws SQLException {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }
        }
        return null;
    }

    public User findById(int id) throws SQLException {
        String sql = "SELECT * FROM users WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }
        }
        return null;
    }

    public List<User> findAll() throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                users.add(mapResultSetToUser(rs));
            }
        }
        return users;
    }

    public List<User> searchUsers(String query) throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users WHERE username LIKE ? OR email LIKE ? LIMIT 20";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, "%" + query + "%");
            pstmt.setString(2, "%" + query + "%");
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    users.add(mapResultSetToUser(rs));
                }
            }
        }
        return users;
    }

    public boolean updateStatus(int userId, String status) throws SQLException {
        String sql = "UPDATE users SET status = ?, last_seen = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, status);
            pstmt.setInt(2, userId);
            boolean success = pstmt.executeUpdate() > 0;
            if (success) {
                backend.util.Logger.debug("User status updated: ID " + userId + " -> " + status);
            }
            return success;
        } catch (SQLException e) {
            backend.util.Logger.error("Error updating user status: ID " + userId, e);
            throw e;
        }
    }

    public boolean updatePassword(int userId, String newHash) throws SQLException {
        String sql = "UPDATE users SET password_hash = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, newHash);
            pstmt.setInt(2, userId);
            boolean success = pstmt.executeUpdate() > 0;
            if (success) {
                backend.util.Logger.info("Password updated for user ID: " + userId);
            }
            return success;
        } catch (SQLException e) {
            backend.util.Logger.error("Error updating password for user ID: " + userId, e);
            throw e;
        }
    }

    public boolean updateCoins(int userId, int newCoins) throws SQLException {
        String sql = "UPDATE users SET coins = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, newCoins);
            pstmt.setInt(2, userId);
            boolean success = pstmt.executeUpdate() > 0;
            if (success) {
                backend.util.Logger.debug("Coins updated for user ID: " + userId + " -> " + newCoins);
            }
            return success;
        } catch (SQLException e) {
            backend.util.Logger.error("Error updating coins for user ID: " + userId, e);
            throw e;
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM users WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            boolean success = pstmt.executeUpdate() > 0;
            if (success) {
                backend.util.Logger.info("User deleted successfully: ID " + id);
            } else {
                backend.util.Logger.debug("No user found to delete: ID " + id);
            }
            return success;
        } catch (SQLException e) {
            backend.util.Logger.error("Error deleting user: ID " + id, e);
            throw e;
        }
    }

    public boolean update(User user) throws SQLException {
        String sql = "UPDATE users SET username = ?, email = ?, role = ?, avatar_path = ?, avatar_url = ?, cover_url = ?, bio = ?, coins = ?, birth_date = ?, phone_number = ?, google_id = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, user.getUsername());
            pstmt.setString(2, user.getEmail());
            pstmt.setString(3, user.getRole());
            pstmt.setString(4, user.getAvatarPath());
            pstmt.setString(5, user.getAvatarUrl());
            pstmt.setString(6, user.getCoverUrl());
            pstmt.setString(7, user.getBio());
            pstmt.setInt(8, user.getCoins());
            pstmt.setString(9, user.getBirthDate());
            pstmt.setString(10, user.getPhoneNumber());
            pstmt.setString(11, user.getGoogleId());
            pstmt.setInt(12, user.getId());
            
            boolean success = pstmt.executeUpdate() > 0;
            if (success) {
                backend.util.Logger.info("User updated: " + user.getEmail());
            }
            return success;
        } catch (SQLException e) {
            backend.util.Logger.error("Error updating user: " + user.getEmail(), e);
            throw e;
        }
    }

    public String getPublicKey(int userId) throws SQLException {
        String sql = "SELECT public_key FROM users WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("public_key");
                }
            }
        }
        return null;
    }

    public String getUsernameById(int userId) {
        String sql = "SELECT username FROM users WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getString("username");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "Unknown User";
    }

    private User mapResultSetToUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getInt("id"));
        user.setUsername(rs.getString("username"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setPublicKey(rs.getString("public_key"));
        user.setEncryptedPrivateKey(rs.getString("encrypted_private_key"));
        user.setRole(rs.getString("role"));
        user.setStatus(rs.getString("status"));
        user.setAvatarPath(rs.getString("avatar_path"));
        user.setAvatarUrl(rs.getString("avatar_url"));
        user.setCoverUrl(rs.getString("cover_url"));
        user.setBio(rs.getString("bio"));
        user.setCoins(rs.getInt("coins"));
        user.setBirthDate(rs.getString("birth_date"));
        user.setPhoneNumber(rs.getString("phone_number"));
        user.setGoogleId(rs.getString("google_id"));
        user.setCreatedAt(rs.getTimestamp("created_at"));
        user.setLastSeen(rs.getTimestamp("last_seen"));
        return user;
    }
}
