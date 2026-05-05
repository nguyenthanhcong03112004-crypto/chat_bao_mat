package admin.management;

import com.formdev.flatlaf.FlatClientProperties;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Date;
import backend.controller.ServerController;

public class ServerSettingsPanel extends JPanel {

    private static final Color BG_COLOR = Color.decode("#F8FAFC");
    private static final Color PANEL_COLOR = Color.decode("#FFFFFF");
    private static final Color BORDER_COLOR = Color.decode("#E2E8F0");
    private static final Color TEXT_DARK = Color.decode("#0F172A");
    private static final Color TEXT_GRAY = Color.decode("#64748B");
    private static final Color SUCCESS_COLOR = Color.decode("#10B981");
    private static final Color DANGER_COLOR = Color.decode("#EF4444");
    private static final Color PRIMARY_COLOR = Color.decode("#3B82F6");

    private ServerController serverController = new ServerController();
    private JTextArea console;
    private JLabel statusBadge;
    private JPanel sessionList;

    public ServerSettingsPanel() {
        setLayout(new BorderLayout(25, 25));
        setBackground(BG_COLOR);
        setBorder(new EmptyBorder(30, 30, 30, 30));

        // --- TOP: HEADER & STATS ---
        add(createHeaderPanel(), BorderLayout.NORTH);

        // --- LEFT: CONFIGURATION ---
        add(createConfigPanel(), BorderLayout.WEST);

        // --- CENTER: CONSOLE & SESSIONS ---
        add(createCenterPanel(), BorderLayout.CENTER);
    }

    private JPanel createHeaderPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);

        JPanel titleGrp = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
        titleGrp.setOpaque(false);
        
        JLabel title = new JLabel("Cấu hình Hệ thống Server");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        title.setForeground(TEXT_DARK);
        titleGrp.add(title);

        statusBadge = new JLabel("● ĐANG CHẠY");
        statusBadge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        statusBadge.setForeground(SUCCESS_COLOR);
        statusBadge.setBackground(new Color(16, 185, 129, 30));
        statusBadge.setOpaque(true);
        statusBadge.setBorder(new EmptyBorder(4, 12, 4, 12));
        statusBadge.putClientProperty("JComponent.roundRect", true);
        titleGrp.add(statusBadge);

        panel.add(titleGrp, BorderLayout.WEST);

        // Stats Cards
        JPanel stats = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 0));
        stats.setOpaque(false);
        stats.add(createMiniStat("Uptime", "12d 4h 22m", SUCCESS_COLOR));
        stats.add(createMiniStat("CPU", "14%", PRIMARY_COLOR));
        stats.add(createMiniStat("RAM", "1.2 GB / 4 GB", Color.decode("#8B5CF6")));
        panel.add(stats, BorderLayout.EAST);

        return panel;
    }

    private JPanel createConfigPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(PANEL_COLOR);
        panel.setBorder(new EmptyBorder(25, 25, 25, 25));
        panel.setPreferredSize(new Dimension(380, 0));
        panel.putClientProperty("JComponent.roundRect", true);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_COLOR, 1, true),
            new EmptyBorder(25, 25, 25, 25)
        ));

        JLabel lbl = new JLabel("Thông số kỹ thuật");
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lbl.setForeground(TEXT_DARK);
        panel.add(lbl);
        panel.add(Box.createVerticalStrut(25));

        panel.add(createInputGroup("Cổng kết nối (TCP Port)", "12345"));
        panel.add(Box.createVerticalStrut(15));
        panel.add(createInputGroup("Giới hạn kết nối tối đa", "10,000"));
        panel.add(Box.createVerticalStrut(15));
        panel.add(createInputGroup("Thời gian Timeout (ms)", "30000"));
        panel.add(Box.createVerticalStrut(30));

        // Controls
        JPanel controls = new JPanel(new GridLayout(2, 2, 12, 12));
        controls.setOpaque(false);
        controls.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));

        controls.add(createActionBtn("Start Server", SUCCESS_COLOR, e -> {
            serverController.startServer();
            logToConsole("Server started on port 12345");
            statusBadge.setText("● ĐANG CHẠY");
            statusBadge.setForeground(SUCCESS_COLOR);
        }));
        controls.add(createActionBtn("Stop Server", DANGER_COLOR, e -> {
            serverController.stopServer();
            logToConsole("Server stopped gracefully.");
            statusBadge.setText("● ĐÃ DỪNG");
            statusBadge.setForeground(DANGER_COLOR);
        }));
        controls.add(createActionBtn("Restart", Color.decode("#F59E0B"), null));
        controls.add(createActionBtn("Clear Logs", TEXT_GRAY, e -> console.setText("> Terminal cleared at " + new Date() + "\n")));

        panel.add(controls);
        return panel;
    }

    private JPanel createCenterPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 25));
        panel.setOpaque(false);

        // Terminal Console
        JPanel terminal = new JPanel(new BorderLayout());
        terminal.setBackground(Color.decode("#0F172A"));
        terminal.setBorder(new EmptyBorder(10, 10, 10, 10));
        terminal.putClientProperty(FlatClientProperties.STYLE, "arc: 16");

        console = new JTextArea();
        console.setBackground(Color.decode("#0F172A"));
        console.setForeground(Color.decode("#38BDF8"));
        console.setFont(new Font("JetBrains Mono", Font.PLAIN, 13));
        console.setEditable(false);
        console.setText("> [INFO] System initialized...\n> [INFO] Checking dependencies...\n> [SUCCESS] Database connected.\n> [READY] Listening on TCP:12345\n");
        
        JScrollPane scroll = new JScrollPane(console);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        terminal.add(scroll, BorderLayout.CENTER);
        
        panel.add(terminal, BorderLayout.CENTER);

        // Sessions Panel
        JPanel sessions = new JPanel(new BorderLayout());
        sessions.setBackground(PANEL_COLOR);
        sessions.putClientProperty(FlatClientProperties.STYLE, "arc: 20");
        sessions.setPreferredSize(new Dimension(0, 280));
        sessions.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.decode("#E2E8F0"), 1, true),
            new EmptyBorder(20, 20, 20, 20)
        ));

        JLabel stitle = new JLabel("Phiên kết nối đang hoạt động");
        stitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        sessions.add(stitle, BorderLayout.NORTH);

        sessionList = new JPanel();
        sessionList.setLayout(new BoxLayout(sessionList, BoxLayout.X_AXIS));
        sessionList.setOpaque(false);

        // Load real sessions
        refreshSessions();

        JScrollPane sScroll = new JScrollPane(sessionList);
        sScroll.setBorder(null);
        sScroll.setOpaque(false);
        sScroll.getViewport().setOpaque(false);
        sessions.add(sScroll, BorderLayout.CENTER);

        panel.add(sessions, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createInputGroup(String label, String value) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 65));
        
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lbl.setForeground(TEXT_GRAY);
        p.add(lbl, BorderLayout.NORTH);

        JTextField f = new JTextField(value);
        f.putClientProperty(FlatClientProperties.STYLE, "arc: 12; margin: 8,12,8,12; background: #F8FAFC");
        p.add(f, BorderLayout.CENTER);
        
        return p;
    }

    private JButton createActionBtn(String text, Color color, java.awt.event.ActionListener al) {
        JButton b = new JButton(text);
        b.setBackground(color);
        b.setForeground(Color.WHITE);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.putClientProperty(FlatClientProperties.STYLE, "arc: 12; borderWidth: 0");
        if (al != null) b.addActionListener(al);
        return b;
    }

    private JPanel createMiniStat(String label, String value, Color color) {
        JPanel p = new JPanel(new BorderLayout(5, 0));
        p.setOpaque(false);
        JLabel v = new JLabel(value);
        v.setFont(new Font("Segoe UI", Font.BOLD, 15));
        v.setForeground(TEXT_DARK);
        JLabel l = new JLabel(label);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        l.setForeground(TEXT_GRAY);
        p.add(v, BorderLayout.NORTH);
        p.add(l, BorderLayout.SOUTH);
        return p;
    }

    private JPanel createSessionCard(String id, String ip, String device) {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBackground(Color.decode("#F1F5F9"));
        p.setBorder(new EmptyBorder(15, 15, 15, 15));
        p.setPreferredSize(new Dimension(220, 150));
        p.setMaximumSize(new Dimension(220, 150));
        p.putClientProperty(FlatClientProperties.STYLE, "arc: 16");

        JLabel idLbl = new JLabel(id);
        idLbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
        p.add(idLbl, BorderLayout.NORTH);

        JPanel center = new JPanel(new GridLayout(2, 1));
        center.setOpaque(false);
        center.add(new JLabel("IP: " + ip));
        JLabel dev = new JLabel(device);
        dev.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        dev.setForeground(TEXT_GRAY);
        center.add(dev);
        p.add(center, BorderLayout.CENTER);

        JButton kick = new JButton("Ngắt kết nối");
        kick.setForeground(DANGER_COLOR);
        kick.setContentAreaFilled(false);
        kick.setBorder(BorderFactory.createLineBorder(DANGER_COLOR, 1, true));
        kick.setCursor(new Cursor(Cursor.HAND_CURSOR));
        kick.addActionListener(e -> {
            sessionList.remove(p);
            sessionList.revalidate();
            sessionList.repaint();
            logToConsole("Kicked user: " + id);
        });
        p.add(kick, BorderLayout.SOUTH);

        return p;
    }

    private void refreshSessions() {
        sessionList.removeAll();
        java.util.Map<Integer, String> sessions = serverController.getActiveSessions();
        sessions.forEach((id, ip) -> {
            sessionList.add(createSessionCard("User ID: " + id, ip, "Active Session"));
            sessionList.add(Box.createHorizontalStrut(15));
        });
        sessionList.revalidate();
        sessionList.repaint();
    }

    private void logToConsole(String msg) {
        console.append("> [" + new Date() + "] " + msg + "\n");
    }
}
