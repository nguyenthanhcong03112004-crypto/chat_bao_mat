package admin.management;

import com.formdev.flatlaf.FlatLightLaf;
import admin.dashboard.AdminDashboardView;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class ServerControlView extends JFrame {

    public ServerControlView() {
        setTitle("Cài đặt Server - Admin");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.add(AdminDashboardView.createAdminSidebar("Cài đặt Server"), BorderLayout.WEST);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Color.decode("#F3F4F6"));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setPreferredSize(new Dimension(0, 72));
        header.setBorder(new EmptyBorder(0, 30, 0, 30));
        header.add(new JLabel("Cài đặt Server & Bảo trì"), BorderLayout.WEST);
        content.add(header, BorderLayout.NORTH);

        JPanel mainArea = new JPanel();
        mainArea.setLayout(new BoxLayout(mainArea, BoxLayout.Y_AXIS));
        mainArea.setBorder(new EmptyBorder(30, 30, 30, 30));
        mainArea.setOpaque(false);

        // Control Panel
        JPanel ctrl = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 15));
        ctrl.setBackground(Color.WHITE);
        ctrl.add(new JButton("Start Server"));
        ctrl.add(new JButton("Stop Server"));
        ctrl.add(new JButton("Restart"));
        mainArea.add(ctrl);
        mainArea.add(Box.createVerticalStrut(20));

        // Logs
        JTextArea logs = new JTextArea();
        logs.setBackground(Color.BLACK);
        logs.setForeground(Color.GREEN);
        logs.setFont(new Font("Consolas", Font.PLAIN, 12));
        logs.setText("[INFO] Server started...\n[INFO] Waiting for connections...\n[CONNECT] USR-001 connected.");
        JScrollPane sp = new JScrollPane(logs);
        sp.setPreferredSize(new Dimension(800, 400));
        mainArea.add(sp);

        content.add(mainArea, BorderLayout.CENTER);
        mainPanel.add(content, BorderLayout.CENTER);
        add(mainPanel);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> { FlatLightLaf.setup(); new ServerControlView().setVisible(true); });
    }
}
