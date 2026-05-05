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
        String sql = "SELECT * FROM messages WHERE (sender_id = ? AND receiver_id = ?) OR (sender_id = ? AND receiver_id = ?) ORDER BY sent_at ASC";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, user1);
            pstmt.setInt(2, user2);
            pstmt.setInt(3, user2);
            pstmt.setInt(4, user1);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    msgs.add(mapResultSetToMessage(rs));
                }
            }
        }
        return msgs;
    }

    public List<Message> findByGroup(int groupId) throws SQLException {
        List<Message> msgs = new ArrayList<>();
        String sql = "SELECT * FROM messages WHERE group_id = ? ORDER BY sent_at ASC";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, groupId);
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
        return msg;
    }
}
