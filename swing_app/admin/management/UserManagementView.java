package admin.management;

import com.formdev.flatlaf.FlatLightLaf;
import admin.dashboard.AdminDashboardView;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class UserManagementView extends JFrame {

    public UserManagementView() {
        setTitle("Quản lý Người dùng - Admin");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.add(AdminDashboardView.createAdminSidebar("Người dùng & Kết nối"), BorderLayout.WEST);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Color.decode("#F3F4F6"));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setPreferredSize(new Dimension(0, 72));
        header.setBorder(new EmptyBorder(0, 30, 0, 30));
        header.add(new JLabel("Người dùng & Kết nối"), BorderLayout.WEST);
        content.add(header, BorderLayout.NORTH);

        // Table
        String[] cols = {"ID", "Người dùng", "Email", "Trạng thái", "Kết nối"};
        Object[][] data = {
            {"#USR-001", "Alice Nguyen", "alice@example.com", "Online", "2 giờ trước"},
            {"#USR-002", "Bob Smith", "bob@example.com", "Offline", "-"},
            {"#USR-003", "Charlie", "charlie@example.com", "Online", "15 phút trước"}
        };
        JTable table = new JTable(new DefaultTableModel(data, cols));
        table.setRowHeight(40);
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(new EmptyBorder(30, 30, 30, 30));
        content.add(sp, BorderLayout.CENTER);

        mainPanel.add(content, BorderLayout.CENTER);
        add(mainPanel);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> { FlatLightLaf.setup(); new UserManagementView().setVisible(true); });
    }
}
