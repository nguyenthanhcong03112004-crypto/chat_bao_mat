package admin.dashboard;

import admin.management.UserManagementPanel;
import admin.management.ServerSettingsPanel;
import admin.management.LogViewerPanel;
import admin.additional.ShopManagementPanel;
import admin.management.ReportManagementPanel;
import admin.management.RoleManagementPanel;
import admin.management.PostManagementPanel;
import admin.management.GroupManagementPanel;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.Socket;
import com.google.gson.JsonObject;
import backend.util.Logger;

public class AdminMainFrame extends JFrame {

    private JPanel contentArea;
    private CardLayout cardLayout;
    private Socket adminSocket;
    private PrintWriter out;

    // Design Tokens (Matching AdminDashboardPanel)
    private static final Color TEXT_MAIN = Color.decode("#1E293B");
    private static final Color TEXT_SUB = Color.decode("#64748B");
    private static final Color ACCENT_BLUE = Color.decode("#2563EB");
    private static final Color ACCENT_RED = Color.decode("#EF4444");
    private static final Color GLASS_BG = new Color(255, 255, 255, 140);
    private static final Color GLASS_BORDER = new Color(255, 255, 255, 200);

    public AdminMainFrame() {
        setTitle("Admin Portal - SecureMultiChat");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1400, 900); // Slightly larger for better data visualization
        setLocationRelativeTo(null);

        // Root Panel with Soft Gradient Background
        JPanel root = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, Color.decode("#EEF2FF"), getWidth(), getHeight(),
                        Color.decode("#F8FAFC")));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };

        // 1. Sidebar Navigation (Glassmorphism)
        root.add(createSidebar("Tổng quan"), BorderLayout.WEST);

        // 2. Content Area (CardLayout)
        cardLayout = new CardLayout();
        contentArea = new JPanel(cardLayout);
        contentArea.setOpaque(false);

        contentArea.add(new AdminDashboardPanel(), "Tổng quan");
        contentArea.add(new UserManagementPanel(), "Người dùng");
        contentArea.add(new PostManagementPanel(), "Bài viết");
        contentArea.add(new RoleManagementPanel(), "Phân quyền");
        contentArea.add(new GroupManagementPanel(), "Quản lý Nhóm");
        contentArea.add(new ServerSettingsPanel(), "Server");
        contentArea.add(new ShopManagementPanel(), "Cửa hàng");
        contentArea.add(new ReportManagementPanel(), "Báo cáo vi phạm");
        contentArea.add(new LogViewerPanel(), "Hệ thống Logs");

        root.add(contentArea, BorderLayout.CENTER);
        add(root);

        new Thread(this::connectToServer).start();
    }

    private void connectToServer() {
        try {
            adminSocket = new Socket("localhost", 12345);
            out = new PrintWriter(adminSocket.getOutputStream(), true);
            JsonObject auth = new JsonObject();
            auth.addProperty("type", "AUTH_ADMIN");
            auth.addProperty("token", "secret_admin_token_123");
            out.println(new com.google.gson.Gson().toJson(auth));
            Logger.info("AdminMainFrame: Đã kết nối đến server với quyền Admin.");
        } catch (IOException e) {
            Logger.error("AdminMainFrame: Không thể kết nối đến server.", e);
        }
    }

    public void sendPushNotification(String message) {
        if (out != null) {
            JsonObject payload = new JsonObject();
            payload.addProperty("type", "SEND_SYSTEM_NOTIFICATION");
            payload.addProperty("message", message);
            out.println(new com.google.gson.Gson().toJson(payload));
            Logger.info("AdminMainFrame: Đã gửi yêu cầu broadcast hệ thống: " + message);
        } else {
            JOptionPane.showMessageDialog(this, "Chưa kết nối đến server, không thể gửi thông báo.", "Lỗi",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private JPanel createSidebar(String activeTitle) {
        JPanel sidebar = new AdminDashboardPanel.GlassPanel(0) { // Full height, no radius on right side
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(GLASS_BG);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(GLASS_BORDER);
                g2.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
                g2.dispose();
            }
        };
        sidebar.setPreferredSize(new Dimension(300, 0));
        sidebar.setLayout(new BorderLayout());
        sidebar.setBorder(new EmptyBorder(35, 15, 35, 15)); // Unified 15px left alignment

        // Header Section
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);
        headerPanel.setBorder(new EmptyBorder(0, 15, 40, 5));

        JLabel title = new JLabel("🛡️ Admin Panel");
        title.setFont(new Font("Inter", Font.BOLD, 24));
        title.setForeground(TEXT_MAIN);
        headerPanel.add(title, BorderLayout.NORTH);

        // Admin Profile Info
        JPanel profilePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 15));
        profilePanel.setOpaque(false);
        profilePanel.setBorder(new EmptyBorder(0, 15, 0, 0));
        JLabel avatar = new JLabel("A", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(ACCENT_BLUE);
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Inter", Font.BOLD, 16));
                g2.drawString("A", 12, 25);
                g2.dispose();
            }
        };
        avatar.setPreferredSize(new Dimension(38, 38));

        JPanel infoText = new JPanel(new GridLayout(2, 1));
        infoText.setOpaque(false);
        JLabel name = new JLabel("Admin User");
        name.setFont(new Font("Inter", Font.BOLD, 14));
        name.setForeground(TEXT_MAIN);
        JLabel role = new JLabel("System Admin");
        role.setFont(new Font("Inter", Font.PLAIN, 12));
        role.setForeground(TEXT_SUB);
        infoText.add(name);
        infoText.add(role);

        profilePanel.add(avatar);
        profilePanel.add(Box.createHorizontalStrut(15));
        profilePanel.add(infoText);
        headerPanel.add(profilePanel, BorderLayout.CENTER);

        sidebar.add(headerPanel, BorderLayout.NORTH);

        // Menu Items
        JPanel menuPanel = new JPanel();
        menuPanel.setLayout(new BoxLayout(menuPanel, BoxLayout.Y_AXIS));
        menuPanel.setOpaque(false);

        String[] menuItems = { "📊  Tổng quan", "👥  Người dùng", "📝  Bài viết", "🔑  Phân quyền", "💬  Quản lý Nhóm",
                "🚩  Báo cáo vi phạm",
                "🖥️  Server", "🛒  Cửa hàng",
                "📁  Hệ thống Logs" };
        String[] keys = { "Tổng quan", "Người dùng", "Bài viết", "Phân quyền", "Quản lý Nhóm", "Báo cáo vi phạm", "Server",
                "Cửa hàng",
                "Hệ thống Logs" };

        for (int i = 0; i < menuItems.length; i++) {
            String itemText = menuItems[i];
            String key = keys[i];
            menuPanel.add(createSidebarButton(itemText, key, activeTitle.equals(key), menuPanel));
            menuPanel.add(Box.createVerticalStrut(10));
        }
        sidebar.add(menuPanel, BorderLayout.CENTER);

        // Logout Section
        JPanel logoutContainer = new JPanel(new BorderLayout());
        logoutContainer.setOpaque(false);
        logoutContainer.setBorder(new EmptyBorder(20, 0, 0, 0));

        JButton logoutBtn = new JButton("🚪  Đăng xuất") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(239, 68, 68, 20));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        logoutBtn.setFont(new Font("Inter", Font.BOLD, 15));
        logoutBtn.setForeground(ACCENT_RED);
        logoutBtn.setContentAreaFilled(false);
        logoutBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        logoutBtn.setBorder(new EmptyBorder(12, 15, 12, 15));
        logoutBtn.setHorizontalAlignment(SwingConstants.LEFT);
        logoutBtn.setPreferredSize(new Dimension(250, 50));
        logoutBtn.addActionListener(e -> {
            dispose();
            core.MainApplication.showLogin();
        });

        logoutContainer.add(logoutBtn, BorderLayout.CENTER);
        sidebar.add(logoutContainer, BorderLayout.SOUTH);

        return sidebar;
    }

    private JButton createSidebarButton(String text, String key, boolean active, JPanel menuPanel) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                if (getForeground().equals(ACCENT_BLUE)) { // Active state
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    GradientPaint gp = new GradientPaint(0, 0, new Color(37, 99, 235, 35), getWidth(), 0,
                            new Color(37, 99, 235, 10));
                    g2.setPaint(gp);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                    g2.setColor(ACCENT_BLUE);
                    g2.fillRoundRect(0, 12, 4, getHeight() - 24, 2, 2);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        btn.setFont(new Font("Inter", active ? Font.BOLD : Font.PLAIN, 15));
        btn.setForeground(active ? ACCENT_BLUE : Color.decode("#475569"));
        btn.setContentAreaFilled(false);
        btn.setBorder(new EmptyBorder(0, 15, 0, 15));
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setMaximumSize(new Dimension(270, 50));
        btn.setPreferredSize(new Dimension(270, 50));

        btn.addActionListener(e -> {
            cardLayout.show(contentArea, key);
            for (Component c : menuPanel.getComponents()) {
                if (c instanceof JButton) {
                    c.setForeground(Color.decode("#475569"));
                    ((JButton) c).setFont(new Font("Inter", Font.PLAIN, 15));
                }
            }
            btn.setForeground(ACCENT_BLUE);
            btn.setFont(new Font("Inter", Font.BOLD, 15));
        });

        return btn;
    }

    @Override
    public void dispose() {
        super.dispose();
        try {
            if (adminSocket != null && !adminSocket.isClosed())
                adminSocket.close();
        } catch (IOException e) {
        }
    }

    public static void main(String[] args) {
        com.formdev.flatlaf.themes.FlatMacLightLaf.setup();
        SwingUtilities.invokeLater(() -> new AdminMainFrame().setVisible(true));
    }
}
