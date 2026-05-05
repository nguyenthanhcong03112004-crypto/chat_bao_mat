package admin.additional;

import com.formdev.flatlaf.FlatLightLaf;
import admin.dashboard.AdminDashboardView;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class GameManagementView extends JFrame {

    public GameManagementView() {
        setTitle("Quản lý Trò chơi - Admin");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.add(AdminDashboardView.createAdminSidebar("Trò chơi"), BorderLayout.WEST);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Color.decode("#F3F4F6"));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setPreferredSize(new Dimension(0, 72));
        header.setBorder(new EmptyBorder(0, 30, 0, 30));
        header.add(new JLabel("Quản lý Trò chơi học tập"), BorderLayout.WEST);
        content.add(header, BorderLayout.NORTH);

        String[] cols = {"Tên Trò Chơi", "Độ Khó", "Câu Hỏi", "Thưởng"};
        Object[][] data = {
            {"Quiz: Bảo mật Mạng", "Dễ", "10", "+50 Coins"},
            {"Mã hóa AES Nâng Cao", "Khó", "15", "+150 Coins"}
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
        SwingUtilities.invokeLater(() -> { FlatLightLaf.setup(); new GameManagementView().setVisible(true); });
    }
}
