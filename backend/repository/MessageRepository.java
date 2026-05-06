package backend.repository;

import backend.db.DatabaseManager;
import backend.model.Message;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MessageRepository {

    public boolean save(Message msg) throws SQLException {
        String sql = "INSERT INTO messages (sender_id, receiver_id, group_id, content, content_type, file_path, file_hash, is_seen, reply_to_message_id) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setInt(1, msg.getSenderId());
            if (msg.getReceiverId() != null) pstmt.setInt(2, msg.getReceiverId()); else pstmt.setNull(2, Types.INTEGER);
            if (msg.getGroupId() != null) pstmt.setInt(3, msg.getGroupId()); else pstmt.setNull(3, Types.INTEGER);
            pstmt.setString(4, msg.getContent());
            pstmt.setString(5, msg.getContentType() != null ? msg.getContentType() : "text");
            pstmt.setString(6, msg.getFilePath());
            pstmt.setString(7, msg.getFileHash());
            pstmt.setBoolean(8, msg.isSeen());
            if (msg.getReplyToMessageId() != null) pstmt.setInt(9, msg.getReplyToMessageId()); else pstmt.setNull(9, Types.INTEGER);

            int affectedRows = pstmt.executeUpdate();
            if (affectedRows == 0) {
                backend.util.Logger.debug("No message saved from " + msg.getSenderId());
                return false;
            }

            try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    msg.setId(generatedKeys.getInt(1));
                }
            }
            backend.util.Logger.info("Message saved: " + msg.getSenderId() + " -> " + (msg.getReceiverId() != null ? msg.getReceiverId() : "Group " + msg.getGroupId()));
            return true;
        } catch (SQLException e) {
            backend.util.Logger.error("Error saving message", e);
            throw e;
        }
    }

    public List<Message> findByConversation(int user1, int user2) throws SQLException {
        List<Message> msgs = new ArrayList<>();
        String sql = "SELECT * FROM messages WHERE ((sender_id = ? AND receiver_id = ?) OR (sender_id = ? AND receiver_id = ?)) " +
                     "AND id NOT IN (SELECT message_id FROM hidden_messages WHERE user_id = ?) ORDER BY sent_at ASC";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, user1);
            pstmt.setInt(2, user2);
            pstmt.setInt(3, user2);
            pstmt.setInt(4, user1);
            pstmt.setInt(5, user1); // currentUser
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    msgs.add(mapResultSetToMessage(rs));
                }
            }
        }
        return msgs;
    }

    public List<Message> findByGroup(int userId, int groupId) throws SQLException {
        List<Message> msgs = new ArrayList<>();
        String sql = "SELECT * FROM messages WHERE group_id = ? AND id NOT IN (SELECT message_id FROM hidden_messages WHERE user_id = ?) ORDER BY sent_at ASC";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, groupId);
            pstmt.setInt(2, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    msgs.add(mapResultSetToMessage(rs));
                }
            }
        }
        return msgs;
    }

    public boolean markAsSeen(int messageId) throws SQLException {
        String sql = "UPDATE messages SET is_seen = 1 WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, messageId);
            return pstmt.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM messages WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
        }
    }

    public boolean unsendMessage(int messageId) throws SQLException {
        String sql = "UPDATE messages SET is_unsent = 1, content = 'Tin nhắn đã bị gỡ', content_type = 'text', file_path = NULL WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, messageId);
            return pstmt.executeUpdate() > 0;
        }
    }

    public boolean hideMessage(int userId, int messageId) throws SQLException {
        String sql = "INSERT IGNORE INTO hidden_messages (user_id, message_id) VALUES (?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, messageId);
            return pstmt.executeUpdate() > 0;
        }
    }

    public boolean pinMessage(int messageId, boolean isPinned) throws SQLException {
        String sql = "UPDATE messages SET is_pinned = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setBoolean(1, isPinned);
            pstmt.setInt(2, messageId);
            return pstmt.executeUpdate() > 0;
        }
    }

    public boolean saveMessage(int userId, int messageId) throws SQLException {
        String sql = "INSERT IGNORE INTO saved_messages (user_id, message_id) VALUES (?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, messageId);
            return pstmt.executeUpdate() > 0;
        }
    }

    public List<Message> searchMessages(int userId, int partnerId, String keyword) throws SQLException {
        List<Message> msgs = new ArrayList<>();
        String sql = "SELECT * FROM messages WHERE ((sender_id = ? AND receiver_id = ?) OR (sender_id = ? AND receiver_id = ?)) " +
                     "AND content LIKE ? AND is_unsent = 0 AND id NOT IN (SELECT message_id FROM hidden_messages WHERE user_id = ?) ORDER BY sent_at DESC";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, partnerId);
            pstmt.setInt(3, partnerId);
            pstmt.setInt(4, userId);
            pstmt.setString(5, "%" + keyword + "%");
            pstmt.setInt(6, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    msgs.add(mapResultSetToMessage(rs));
                }
            }
        }
        return msgs;
    }

    public List<Message> getMediaMessages(int userId, int partnerId, String type) throws SQLException {
        List<Message> msgs = new ArrayList<>();
        String sql = "SELECT * FROM messages WHERE ((sender_id = ? AND receiver_id = ?) OR (sender_id = ? AND receiver_id = ?)) " +
                     "AND content_type = ? AND is_unsent = 0 AND id NOT IN (SELECT message_id FROM hidden_messages WHERE user_id = ?) ORDER BY sent_at DESC";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, partnerId);
            pstmt.setInt(3, partnerId);
            pstmt.setInt(4, userId);
            pstmt.setString(5, type);
            pstmt.setInt(6, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    msgs.add(mapResultSetToMessage(rs));
                }
            }
        }
        return msgs;
    }

    private Message mapResultSetToMessage(ResultSet rs) throws SQLException {
        Message msg = new Message();
        msg.setId(rs.getInt("id"));
        msg.setSenderId(rs.getInt("sender_id"));
        int rid = rs.getInt("receiver_id");
        if (!rs.wasNull()) msg.setReceiverId(rid);
        int gid = rs.getInt("group_id");
        if (!rs.wasNull()) msg.setGroupId(gid);
        msg.setContent(rs.getString("content"));
        msg.setContentType(rs.getString("content_type"));
        msg.setFilePath(rs.getString("file_path"));
        msg.setFileHash(rs.getString("file_hash"));
        msg.setSeen(rs.getBoolean("is_seen"));
        msg.setSentAt(rs.getTimestamp("sent_at"));
        int rtmId = rs.getInt("reply_to_message_id");
        if (!rs.wasNull()) msg.setReplyToMessageId(rtmId);
        
        // Use column existence check to support older schemas
        try { msg.setUnsent(rs.getBoolean("is_unsent")); } catch (Exception e) { /* ignore */ }
        try { msg.setPinned(rs.getBoolean("is_pinned")); } catch (Exception e) { /* ignore */ }
        
        return msg;
    }
}
