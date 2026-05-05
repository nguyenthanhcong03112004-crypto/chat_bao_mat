package backend.repository;

import backend.db.DatabaseManager;
import backend.model.Report;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ReportRepository {

    public List<Report> getAllReports() {
        List<Report> reports = new ArrayList<>();
        String sql = "SELECT r.*, u1.username as reporter, u2.username as reported " +
                     "FROM reports r " +
                     "LEFT JOIN users u1 ON r.reporter_id = u1.id " +
                     "LEFT JOIN users u2 ON r.reported_user_id = u2.id " +
                     "ORDER BY r.created_at DESC";
        
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                Report report = new Report();
                report.setId(rs.getInt("id"));
                report.setReporterId(rs.getInt("reporter_id"));
                report.setReporterName(rs.getString("reporter"));
                report.setReportedUserId(rs.getInt("reported_user_id"));
                report.setReportedUserName(rs.getString("reported"));
                report.setTargetType(rs.getString("target_type"));
                report.setTargetId(rs.getInt("target_id"));
                report.setReason(rs.getString("reason"));
                report.setDetails(rs.getString("details"));
                report.setStatus(rs.getString("status"));
                report.setCreatedAt(rs.getTimestamp("created_at"));
                reports.add(report);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return reports;
    }

    public boolean updateStatus(int id, String status) {
        String sql = "UPDATE reports SET status = ? WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, status);
            stmt.setInt(2, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
