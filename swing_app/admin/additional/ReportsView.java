package admin.additional;

import com.formdev.flatlaf.FlatLightLaf;
import admin.dashboard.AdminDashboardView;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class ReportsView extends JFrame {

    public ReportsView() {
        setTitle("Báo cáo & Thống kê - Admin");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.add(AdminDashboardView.createAdminSidebar("Báo cáo"), BorderLayout.WEST);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Color.decode("#F3F4F6"));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setPreferredSize(new Dimension(0, 72));
        header.setBorder(new EmptyBorder(0, 30, 0, 30));
        header.add(new JLabel("Báo cáo & Thống kê hệ thống"), BorderLayout.WEST);
        content.add(header, BorderLayout.NORTH);

        JPanel mainArea = new JPanel();
        mainArea.setLayout(new BoxLayout(mainArea, BoxLayout.Y_AXIS));
        mainArea.setBorder(new EmptyBorder(30, 30, 30, 30));
        mainArea.setOpaque(false);

        JPanel chartPlaceholder = new JPanel(new BorderLayout());
        chartPlaceholder.setBackground(Color.WHITE);
        chartPlaceholder.setPreferredSize(new Dimension(800, 300));
        chartPlaceholder.add(new JLabel("Biểu đồ Thống kê (Chart Area)", SwingConstants.CENTER));
        mainArea.add(chartPlaceholder);
        mainArea.add(Box.createVerticalStrut(30));

        JPanel tableArea = new JPanel(new BorderLayout());
        tableArea.setBackground(Color.WHITE);
        tableArea.add(new JLabel("Lịch sử giao dịch", SwingConstants.CENTER));
        tableArea.setPreferredSize(new Dimension(800, 200));
        mainArea.add(tableArea);

        content.add(mainArea, BorderLayout.CENTER);
        mainPanel.add(content, BorderLayout.CENTER);
        add(mainPanel);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> { FlatLightLaf.setup(); new ReportsView().setVisible(true); });
    }
}
