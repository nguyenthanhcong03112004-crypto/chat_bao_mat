package backend.repository;

import backend.db.DatabaseManager;
import backend.model.Group;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class GroupRepository {

    public boolean save(Group group) throws SQLException {
        String sql = "INSERT INTO groups_ (name, creator_id) VALUES (?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, group.getName());
            pstmt.setInt(2, group.getCreatorId());
            
            int affectedRows = pstmt.executeUpdate();
            if (affectedRows == 0) return false;

            try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    group.setId(generatedKeys.getInt(1));
                }
            }
            backend.util.Logger.info("Group created: " + group.getName() + " (ID: " + group.getId() + ")");
            return true;
        } catch (SQLException e) {
            backend.util.Logger.error("Error creating group: " + group.getName(), e);
            throw e;
        }
    }

    public boolean addMember(int groupId, int userId) throws SQLException {
        String sql = "INSERT IGNORE INTO group_members (group_id, user_id) VALUES (?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, groupId);
            pstmt.setInt(2, userId);
            int rows = pstmt.executeUpdate();
            if (rows > 0) {
                backend.util.Logger.debug("Member added to group: User " + userId + " -> Group " + groupId);
            }
            return rows > 0;
        } catch (SQLException e) {
            backend.util.Logger.error("Error adding member " + userId + " to group " + groupId, e);
            throw e;
        }
    }

    public List<Integer> getGroupMembers(int groupId) throws SQLException {
        List<Integer> members = new ArrayList<>();
        String sql = "SELECT user_id FROM group_members WHERE group_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, groupId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    members.add(rs.getInt("user_id"));
                }
            }
        }
        return members;
    }

    public List<Group> findAll() throws SQLException {
        List<Group> groups = new ArrayList<>();
        String sql = "SELECT * FROM groups_";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Group g = new Group();
                    g.setId(rs.getInt("id"));
                    g.setName(rs.getString("name"));
                    g.setCreatorId(rs.getInt("creator_id"));
                    g.setCreatedAt(rs.getTimestamp("created_at"));
                    groups.add(g);
                }
            }
        }
        return groups;
    }

    public List<Group> findByUser(int userId) throws SQLException {
        List<Group> groups = new ArrayList<>();
        String sql = "SELECT g.* FROM groups_ g JOIN group_members gm ON g.id = gm.group_id WHERE gm.user_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Group g = new Group();
                    g.setId(rs.getInt("id"));
                    g.setName(rs.getString("name"));
                    g.setCreatorId(rs.getInt("creator_id"));
                    g.setCreatedAt(rs.getTimestamp("created_at"));
                    groups.add(g);
                }
            }
        }
        return groups;
    }
}
