package backend.repository;

import backend.db.DatabaseManager;
import backend.model.Role;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RoleRepository {

    public List<Role> getAllRoles() {
        List<Role> roles = new ArrayList<>();
        String sql = "SELECT * FROM roles";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Role role = new Role();
                role.setId(rs.getInt("id"));
                role.setName(rs.getString("name"));
                role.setPermissions(rs.getString("permissions"));
                role.setColorHex(rs.getString("color_hex"));
                roles.add(role);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return roles;
    }

    public List<Object[]> getAdminsWithRoles() {
        List<Object[]> admins = new ArrayList<>();
        String sql = "SELECT u.id, u.username, r.name as role_name, r.permissions, u.status " +
                     "FROM users u " +
                     "JOIN roles r ON u.role_id = r.id " +
                     "WHERE u.role = 'admin'";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                admins.add(new Object[] {
                    "ADM-" + String.format("%03d", rs.getInt("id")),
                    rs.getString("username"),
                    rs.getString("role_name"),
                    rs.getString("permissions"),
                    rs.getString("status").equals("online") ? "Hoạt động" : "Tạm khóa",
                    ""
                });
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return admins;
    }

    public boolean updatePermissions(int roleId, String permissions) {
        String sql = "UPDATE roles SET permissions = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, permissions);
            stmt.setInt(2, roleId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
