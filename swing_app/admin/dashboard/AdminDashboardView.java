package admin.dashboard;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.themes.FlatMacLightLaf;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;
import backend.controller.StatsController;

public class AdminDashboardView extends JFrame {

    private static final Color BG_GRADIENT_START = Color.decode("#EEF2FF"); // Softer Indigo
    private static final Color BG_GRADIENT_END = Color.decode("#F8FAFC"); // Slate 50
    private static final Color GLASS_BG = new Color(255, 255, 255, 140);
    private static final Color GLASS_BORDER = new Color(255, 255, 255, 200);
    private static final Color ACCENT_BLUE = Color.decode("#2563EB");
    private static final Color ACCENT_RED = Color.decode("#EF4444");
    private static final Color TEXT_MAIN = Color.decode("#1E293B");
    private static final Color TEXT_SUB = Color.decode("#64748B");

    public AdminDashboardView() {
        setTitle("Admin Panel - SecureMultiChat");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1300, 800);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0, 0, BG_GRADIENT_START, getWidth(), getHeight(), BG_GRADIENT_END);
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };

        root.add(createSidebar("Tổng quan"), BorderLayout.WEST);
        root.add(createMainContent(), BorderLayout.CENTER);

        setContentPane(root);
    }

    public JPanel createSidebar(String activeTitle) {
        JPanel sidebar = new GlassPanel(24);
        sidebar.setPreferredSize(new Dimension(300, 0));
        sidebar.setLayout(new BorderLayout());
        sidebar.setBorder(new EmptyBorder(35, 25, 35, 25));

        // Header Section
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);
        headerPanel.setBorder(new EmptyBorder(0, 5, 40, 5));

        JLabel title = new JLabel("🛡️ Admin Panel");
        title.setFont(new Font("Inter", Font.BOLD, 24));
        title.setForeground(TEXT_MAIN);
        headerPanel.add(title, BorderLayout.NORTH);

        // Admin Profile Info (Add this to align with description)
        JPanel profilePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 15));
        profilePanel.setOpaque(false);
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
        profilePanel.add(infoText);
        headerPanel.add(profilePanel, BorderLayout.CENTER);

        sidebar.add(headerPanel, BorderLayout.NORTH);

        // Menu Items
        JPanel menuPanel = new JPanel();
        menuPanel.setLayout(new BoxLayout(menuPanel, BoxLayout.Y_AXIS));
        menuPanel.setOpaque(false);

        menuPanel.add(createMenuItem("📊 Tổng quan", activeTitle.equals("Tổng quan")));
        menuPanel.add(Box.createVerticalStrut(8));
        menuPanel.add(createMenuItem("👥 Người dùng", activeTitle.contains("Người dùng")));
        menuPanel.add(Box.createVerticalStrut(8));
        menuPanel.add(createMenuItem("🔑 Phân quyền", activeTitle.contains("Phân quyền")));
        menuPanel.add(Box.createVerticalStrut(8));
        menuPanel.add(createMenuItem("💬 Quản lý Nhóm", activeTitle.contains("Nhóm")));
        menuPanel.add(Box.createVerticalStrut(8));
        menuPanel.add(createMenuItem("🚩 Báo cáo vi phạm", activeTitle.contains("Báo cáo")));
        menuPanel.add(Box.createVerticalStrut(8));
        menuPanel.add(createMenuItem("🖥️ Server", activeTitle.contains("Server")));
        menuPanel.add(Box.createVerticalStrut(8));
        menuPanel.add(createMenuItem("🛒 Cửa hàng", activeTitle.contains("Cửa hàng")));
        menuPanel.add(Box.createVerticalStrut(8));
        menuPanel.add(createMenuItem("📁 Hệ thống Logs", activeTitle.contains("Logs")));
        sidebar.add(menuPanel, BorderLayout.CENTER);

        // Logout Section
        JPanel logoutContainer = new JPanel(new BorderLayout());
        logoutContainer.setOpaque(false);
        logoutContainer.setBorder(new EmptyBorder(20, 0, 0, 0));

        JButton logoutBtn = new JButton("🚪 Đăng xuất") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(239, 68, 68, 20)); // Subtle red tint
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        logoutBtn.setFont(new Font("Inter", Font.BOLD, 15));
        logoutBtn.setForeground(ACCENT_RED);
        logoutBtn.setContentAreaFilled(false);
        logoutBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        logoutBtn.setBorder(new EmptyBorder(12, 0, 12, 0));
        logoutBtn.setHorizontalAlignment(SwingConstants.CENTER);
        logoutBtn.setPreferredSize(new Dimension(250, 50));

        logoutContainer.add(logoutBtn, BorderLayout.CENTER);
        sidebar.add(logoutContainer, BorderLayout.SOUTH);

        return sidebar;
    }

    private JPanel createMenuItem(String text, boolean active) {
        JPanel p = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                if (active) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    // Full-width background highlight
                    GradientPaint gp = new GradientPaint(0, 0, new Color(37, 99, 235, 35), getWidth(), 0,
                            new Color(37, 99, 235, 10));
                    g2.setPaint(gp);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                    // Blue accent line on the far left
                    g2.setColor(ACCENT_BLUE);
                    g2.fillRoundRect(0, 12, 4, getHeight() - 24, 2, 2);
                    g2.dispose();
                }
            }
        };
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(250, 48));
        p.setPreferredSize(new Dimension(250, 48));

        JLabel l = new JLabel(text);
        l.setFont(new Font("Inter", active ? Font.BOLD : Font.PLAIN, 15));
        l.setForeground(active ? ACCENT_BLUE : Color.decode("#475569"));
        l.setBorder(new EmptyBorder(0, 15, 0, 15)); // Adjusted padding for alignment
        p.add(l, BorderLayout.CENTER);
        return p;
    }

    // Static method for other views to use the sidebar
    public static JPanel createAdminSidebar(String activeTitle) {
        AdminDashboardView dummy = new AdminDashboardView();
        return dummy.createSidebar(activeTitle);
    }

    private StatsController statsController = new StatsController();

    private JPanel createMainContent() {
        JPanel main = new JPanel(new BorderLayout(0, 25));
        main.setOpaque(false);
        main.setBorder(new EmptyBorder(30, 30, 30, 30));

        JPanel scrollContent = new JPanel();
        scrollContent.setLayout(new BoxLayout(scrollContent, BoxLayout.Y_AXIS));
        scrollContent.setOpaque(false);

        // 1. Post Creation Box (NEW)
        scrollContent.add(new PostCreationPanel());
        scrollContent.add(Box.createVerticalStrut(25));

        // 2. Top Cards
        java.util.Map<String, Integer> stats = statsController.getDashboardStats();
        JPanel cardsPanel = new JPanel(new GridLayout(1, 4, 20, 0));
        cardsPanel.setOpaque(false);
        cardsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 160));
        cardsPanel.add(createStatsCard("Tổng người dùng", String.valueOf(stats.getOrDefault("totalUsers", 0)), "👥", Color.decode("#3B82F6"), 85));
        cardsPanel.add(createStatsCard("Đang trực tuyến", String.valueOf(stats.getOrDefault("onlineUsers", 0)), "🟢", Color.decode("#10B981"), 45));
        cardsPanel.add(createStatsCard("Tin nhắn/Hôm nay", String.valueOf(stats.getOrDefault("messagesToday", 0)), "💬", Color.decode("#F59E0B"), 70));
        cardsPanel.add(createStatsCard("Vật phẩm Shop", String.valueOf(stats.getOrDefault("totalItems", 0)), "⚡", Color.decode("#8B5CF6"), 30));
        scrollContent.add(cardsPanel);
        scrollContent.add(Box.createVerticalStrut(25));

        // 3. Middle Charts
        JPanel chartsPanel = new JPanel(new GridLayout(1, 2, 25, 0));
        chartsPanel.setOpaque(false);
        chartsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 380));
        chartsPanel.add(createLineBarChartPanel());
        chartsPanel.add(create3DPieChartPanel());
        scrollContent.add(chartsPanel);

        // 4. Heatmap Chart (NEW)
        scrollContent.add(Box.createVerticalStrut(25));
        scrollContent.add(createHeatmapPanel());

        JScrollPane scrollPane = new JScrollPane(scrollContent);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        main.add(scrollPane, BorderLayout.CENTER);

        // 4. Bottom Refresh Button
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setOpaque(false);
        JButton refreshBtn = new JButton("🔄 Làm mới dữ liệu (Real-time)") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 180));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                g2.setColor(new Color(0, 0, 0, 20));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 15, 15);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        refreshBtn.setFont(new Font("Inter", Font.BOLD, 14));
        refreshBtn.setForeground(TEXT_MAIN);
        refreshBtn.setContentAreaFilled(false);
        refreshBtn.setBorder(new EmptyBorder(10, 20, 10, 20));
        refreshBtn.addActionListener(e -> {
            main.removeAll();
            main.add(createMainContent(), BorderLayout.CENTER);
            main.revalidate();
            main.repaint();
        });
        bottom.add(refreshBtn);
        main.add(bottom, BorderLayout.SOUTH);

        return main;
    }

    // --- NEW: POST CREATION PANEL ---
    class PostCreationPanel extends GlassPanel {
        public PostCreationPanel() {
            super(24);
            setLayout(new BorderLayout(15, 15));
            setBorder(new EmptyBorder(20, 25, 20, 25));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));

            // Input Row
            JPanel inputRow = new JPanel(new BorderLayout(15, 0));
            inputRow.setOpaque(false);

            // Mock Avatar
            JPanel avatar = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(ACCENT_BLUE);
                    g2.fillOval(0, 0, getWidth(), getHeight());
                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("Inter", Font.BOLD, 18));
                    g2.drawString("A", 15, 30);
                    g2.dispose();
                }
            };
            avatar.setPreferredSize(new Dimension(45, 45));
            inputRow.add(avatar, BorderLayout.WEST);

            JTextArea postInput = new JTextArea(2, 20);
            postInput.setLineWrap(true);
            postInput.setWrapStyleWord(true);
            postInput.setFont(new Font("Inter", Font.PLAIN, 15));
            postInput.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Thông báo cho toàn thể người dùng...");
            postInput.putClientProperty(FlatClientProperties.STYLE,
                    "arc: 15; background: #F1F5F9; margin: 10,15,10,15");

            JScrollPane scrollInput = new JScrollPane(postInput);
            scrollInput.setBorder(null);
            scrollInput.setOpaque(false);
            scrollInput.getViewport().setOpaque(false);
            inputRow.add(scrollInput, BorderLayout.CENTER);
            add(inputRow, BorderLayout.NORTH);

            // Actions Row
            JPanel actionsRow = new JPanel(new BorderLayout());
            actionsRow.setOpaque(false);

            JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
            toolbar.setOpaque(false);
            String[] tools = { "📷", "🎥", "📎", "😊", "📍" };
            for (String tool : tools) {
                JLabel btn = new JLabel(tool);
                btn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
                btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
                toolbar.add(btn);
            }
            actionsRow.add(toolbar, BorderLayout.WEST);

            JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
            rightActions.setOpaque(false);

            JComboBox<String> privacy = new JComboBox<>(new String[] { "🌐 Công khai", "👥 Nhóm", "🔒 Admin" });
            privacy.putClientProperty(FlatClientProperties.STYLE, "arc: 10; background: #FFFFFF");
            rightActions.add(privacy);

            JButton postBtn = new JButton("Đăng Bài") {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    GradientPaint gp = new GradientPaint(0, 0, ACCENT_BLUE, getWidth(), 0, Color.decode("#1D4ED8"));
                    g2.setPaint(gp);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            postBtn.setForeground(Color.WHITE);
            postBtn.setFont(new Font("Inter", Font.BOLD, 14));
            postBtn.setContentAreaFilled(false);
            postBtn.setBorder(new EmptyBorder(8, 20, 8, 20));
            postBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            postBtn.addActionListener(e -> {
                String message = postInput.getText().trim();
                if (!message.isEmpty()) {
                    // Legacy code: notification sending logic moved to AdminMainFrame
                    JOptionPane.showMessageDialog(PostCreationPanel.this, 
                        "Thông báo đã được ghi nhận (Legacy View): " + message, 
                        "Thành công", JOptionPane.INFORMATION_MESSAGE);
                    postInput.setText("");
                } else {
                    JOptionPane.showMessageDialog(PostCreationPanel.this, "Vui lòng nhập nội dung thông báo.",
                            "Cảnh báo", JOptionPane.WARNING_MESSAGE);
                }
            });
            rightActions.add(postBtn);

            actionsRow.add(rightActions, BorderLayout.EAST);
            add(actionsRow, BorderLayout.SOUTH);
        }
    }

    private JPanel createStatsCard(String title, String value, String ghostIcon, Color color, int progress) {
        GlassPanel card = new GlassPanel(24) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Top Light Strip (Progress/Glow)
                g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 40));
                g2.fillRoundRect(20, 15, getWidth() - 40, 4, 2, 2);
                g2.setColor(color);
                g2.fillRoundRect(20, 15, (int) ((getWidth() - 40) * (progress / 100.0)), 4, 2, 2);

                g2.dispose();
            }
        };
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(25, 20, 20, 20));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font("Inter", Font.BOLD, 14));
        titleLbl.setForeground(TEXT_SUB);

        JLabel valLbl = new JLabel(value);
        valLbl.setFont(new Font("Inter", Font.BOLD, 32));
        valLbl.setForeground(TEXT_MAIN);

        // Ghost Icon using custom paint on the container
        JPanel textContainer = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 85));
                g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 25));
                g2.drawString(ghostIcon, getWidth() - 85, getHeight() + 15);
                g2.dispose();
            }
        };
        textContainer.setOpaque(false);
        textContainer.add(titleLbl, BorderLayout.NORTH);
        textContainer.add(valLbl, BorderLayout.CENTER);

        card.add(textContainer, BorderLayout.CENTER);
        return card;
    }

    // --- 1. BIỂU ĐỒ LINE + BAR (GLASSMORPHISM) ---
    private JPanel createLineBarChartPanel() {
        GlassPanel p = new GlassPanel(24);
        p.setLayout(new BorderLayout());
        p.setBorder(new EmptyBorder(25, 25, 25, 25));

        JLabel title = new JLabel("Số lượng kết nối (Tuần này)");
        title.setFont(new Font("Inter", Font.BOLD, 18));
        title.setForeground(TEXT_MAIN);
        p.add(title, BorderLayout.NORTH);

        JPanel chartArea = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int width = getWidth();
                int height = getHeight();
                int[] data = { 40, 65, 50, 90, 70, 110, 85 };
                int max = 120;
                int barW = 38;
                int gap = (width - (data.length * barW)) / (data.length + 1);

                GeneralPath path = new GeneralPath();
                List<Point> points = new ArrayList<>();

                for (int i = 0; i < data.length; i++) {
                    int barH = (int) (((double) data[i] / max) * (height - 60));
                    int x = gap + (i * (barW + gap));
                    int y = height - 30 - barH;

                    // Vẽ Bar (Red Gradient)
                    GradientPaint barGp = new GradientPaint(x, y, new Color(239, 68, 68, 120), x, y + barH,
                            new Color(239, 68, 68, 20));
                    g2.setPaint(barGp);
                    g2.fillRoundRect(x, y, barW, barH, 12, 12);

                    points.add(new Point(x + barW / 2, y));
                }

                // Vẽ Smooth Line chart (Cubic Spline approximation)
                g2.setColor(ACCENT_RED);
                g2.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                path.moveTo(points.get(0).x, points.get(0).y);
                for (int i = 0; i < points.size() - 1; i++) {
                    Point p1 = points.get(i);
                    Point p2 = points.get(i + 1);
                    int ctrlX1 = p1.x + (p2.x - p1.x) / 2;
                    path.curveTo(ctrlX1, p1.y, ctrlX1, p2.y, p2.x, p2.y);
                }
                g2.draw(path);

                // Vẽ các điểm Point
                for (Point pt : points) {
                    g2.setColor(Color.WHITE);
                    g2.fillOval(pt.x - 6, pt.y - 6, 12, 12);
                    g2.setColor(ACCENT_RED);
                    g2.setStroke(new BasicStroke(2));
                    g2.drawOval(pt.x - 6, pt.y - 6, 12, 12);
                }
            }
        };
        chartArea.setOpaque(false);
        p.add(chartArea, BorderLayout.CENTER);
        return p;
    }

    // --- 2. BIỂU ĐỒ TRÒN 3D (NEO-BRUTALISM) ---
    private JPanel create3DPieChartPanel() {
        GlassPanel p = new GlassPanel(24);
        p.setLayout(new BorderLayout());
        p.setBorder(new EmptyBorder(25, 25, 25, 25));

        JLabel title = new JLabel("Trạng thái Hoạt động");
        title.setFont(new Font("Inter", Font.BOLD, 18));
        title.setForeground(TEXT_MAIN);
        p.add(title, BorderLayout.NORTH);

        JPanel chartArea = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = 220, h = 140;
                int x = (getWidth() - w) / 2;
                int y = (getHeight() - h) / 2 - 20;

                // Độ sâu 3D (Thực tế hơn với Gradient)
                int depth = 28;
                Color purpleTop = Color.decode("#8B5CF6");
                Color redTop = Color.decode("#EF4444");

                // Vẽ Side Faces (Depth)
                for (int i = depth; i > 0; i--) {
                    g2.setColor(new Color(100, 60, 200, 150));
                    g2.fill(new Arc2D.Double(x, y + i, w, h, 0, 240, Arc2D.PIE));
                    g2.setColor(new Color(180, 40, 40, 150));
                    g2.fill(new Arc2D.Double(x, y + i, w, h, 240, 120, Arc2D.PIE));
                }

                // Vẽ Top Faces
                g2.setColor(purpleTop);
                g2.fill(new Arc2D.Double(x, y, w, h, 0, 240, Arc2D.PIE));
                g2.setColor(redTop);
                g2.fill(new Arc2D.Double(x, y, w, h, 240, 120, Arc2D.PIE));

                // Legend mờ sắc nét
                g2.setFont(new Font("Inter", Font.BOLD, 14));
                g2.setColor(purpleTop);
                g2.fillRoundRect(x - 10, y + 175, 12, 12, 4, 4);
                g2.setColor(TEXT_MAIN);
                g2.drawString("Online (66%)", x + 10, y + 186);

                g2.setColor(redTop);
                g2.fillRoundRect(x + 120, y + 175, 12, 12, 4, 4);
                g2.setColor(TEXT_MAIN);
                g2.drawString("Offline (34%)", x + 140, y + 186);

                g2.dispose();
            }
        };
        chartArea.setOpaque(false);
        p.add(chartArea, BorderLayout.CENTER);
        return p;
    }

    // --- 3. BIỂU ĐỒ HEATMAP (TẦN SUẤT HOẠT ĐỘNG) ---
    private JPanel createHeatmapPanel() {
        GlassPanel p = new GlassPanel(24);
        p.setLayout(new BorderLayout());
        p.setBorder(new EmptyBorder(25, 25, 25, 25));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 300));
        p.setPreferredSize(new Dimension(0, 300));

        JLabel title = new JLabel("Tần suất hoạt động theo giờ (Heatmap)");
        title.setFont(new Font("Inter", Font.BOLD, 18));
        title.setForeground(TEXT_MAIN);
        p.add(title, BorderLayout.NORTH);

        JPanel chartArea = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                int padX = 40;
                int padY = 20;
                int cols = 24;
                int rows = 7;
                int cellW = (w - padX) / cols;
                int cellH = (h - padY) / rows;

                String[] days = { "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun" };
                g2.setFont(new Font("Inter", Font.PLAIN, 12));

                for (int r = 0; r < rows; r++) {
                    g2.setColor(TEXT_SUB);
                    g2.drawString(days[r], 0, padY + r * cellH + cellH / 2 + 5);
                    for (int c = 0; c < cols; c++) {
                        double intensity = (c > 8 && c < 18) ? (0.4 + Math.random() * 0.6) : (Math.random() * 0.3); // Giả
                                                                                                                    // lập
                                                                                                                    // dữ
                                                                                                                    // liệu
                                                                                                                    // traffic
                        g2.setColor(new Color(37, 99, 235, (int) (intensity * 255))); // Màu Blue Accents với cường độ
                                                                                      // Alpha
                        g2.fillRoundRect(padX + c * cellW + 2, padY + r * cellH + 2, cellW - 4, cellH - 4, 6, 6);
                    }
                }
                g2.setColor(TEXT_SUB);
                for (int c = 0; c <= cols; c += 4)
                    g2.drawString(c + "h", padX + c * cellW, h - 2);
                g2.dispose();
            }
        };
        chartArea.setOpaque(false);
        p.add(chartArea, BorderLayout.CENTER);
        return p;
    }

    // Lớp hỗ trợ hiệu ứng Glassmorphism
    static class GlassPanel extends JPanel {
        private int radius;

        public GlassPanel(int radius) {
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Background blur/glass effect
            g2.setColor(GLASS_BG);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);

            // Border glow/highlight
            g2.setColor(GLASS_BORDER);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);

            g2.dispose();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FlatMacLightLaf.setup();
            new AdminDashboardView().setVisible(true);
        });
    }
}