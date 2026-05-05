package admin.dashboard;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import backend.controller.StatsController;

public class AdminDashboardPanel extends JPanel {

    private static final Color GLASS_BG = new Color(255, 255, 255, 140);
    private static final Color GLASS_BORDER = new Color(255, 255, 255, 200);
    private static final Color ACCENT_RED = Color.decode("#EF4444");
    private static final Color TEXT_MAIN = Color.decode("#1E293B");
    private static final Color TEXT_SUB = Color.decode("#64748B");

    private JLabel totalUsersVal;
    private JLabel onlineUsersVal;
    private JLabel messagesVal;
    private JLabel totalGroupsVal;
    private StatsController statsController;

    // Chart data loaded from DB
    private int[] weeklyData = new int[7];
    private int[] onlineOffline = {0, 0};
    private int[][] heatmapData = new int[7][24];
    private int heatmapMax = 1;
    private JPanel barChartArea;
    private JPanel pieChartArea;
    private JPanel heatChartArea;
    private JPanel logsArea;
    private List<Map<String, Object>> recentLogs = new ArrayList<>();

    public AdminDashboardPanel() {
        this.statsController = new StatsController();
        setLayout(new BorderLayout());
        setOpaque(false);

        JPanel content = createMainContent();
        add(content, BorderLayout.CENTER);

        // Initial data load
        refreshData();
    }

    private JPanel createMainContent() {
        JPanel main = new JPanel(new BorderLayout(0, 25));
        main.setOpaque(false);
        main.setBorder(new EmptyBorder(30, 30, 30, 30));

        JPanel scrollContent = new JPanel();
        scrollContent.setLayout(new BoxLayout(scrollContent, BoxLayout.Y_AXIS));
        scrollContent.setOpaque(false);

        // (Post Creation Box moved to Post Management page)
        scrollContent.add(Box.createVerticalStrut(25));

        // 2. Top Cards
        JPanel cardsPanel = new JPanel(new GridLayout(1, 4, 20, 0));
        cardsPanel.setOpaque(false);
        cardsPanel.setPreferredSize(new Dimension(1200, 160));
        cardsPanel.setMaximumSize(new Dimension(2000, 160));

        totalUsersVal = new JLabel("0");
        onlineUsersVal = new JLabel("0");
        messagesVal = new JLabel("0");
        totalGroupsVal = new JLabel("0");

        cardsPanel.add(createStatsCard("Tổng người dùng", totalUsersVal, "👥", Color.decode("#3B82F6"), 85));
        cardsPanel.add(createStatsCard("Đang trực tuyến", onlineUsersVal, "🟢", Color.decode("#10B981"), 45));
        cardsPanel.add(createStatsCard("Tin nhắn hôm nay", messagesVal, "💬", Color.decode("#F59E0B"), 70));
        cardsPanel.add(createStatsCard("Tổng số nhóm", totalGroupsVal, "⚡", Color.decode("#8B5CF6"), 30));
        scrollContent.add(cardsPanel);
        scrollContent.add(Box.createVerticalStrut(25));

        // 3. Middle Charts
        JPanel chartsPanel = new JPanel(new GridLayout(1, 2, 25, 0));
        chartsPanel.setOpaque(false);
        chartsPanel.setPreferredSize(new Dimension(1200, 380));
        chartsPanel.setMaximumSize(new Dimension(2000, 380));
        chartsPanel.add(createLineBarChartPanel());
        chartsPanel.add(create3DPieChartPanel());
        scrollContent.add(chartsPanel);

        // 4. Heatmap Chart
        scrollContent.add(Box.createVerticalStrut(25));
        JPanel heatmapPanel = createHeatmapPanel();
        heatmapPanel.setMaximumSize(new Dimension(2000, 300));
        scrollContent.add(heatmapPanel);

        // 5. Recent Logs
        scrollContent.add(Box.createVerticalStrut(25));
        scrollContent.add(createLogsTablePanel());


        JScrollPane scrollPane = new JScrollPane(scrollContent);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        main.add(scrollPane, BorderLayout.CENTER);

        // 5. Bottom Refresh Button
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
        refreshBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        refreshBtn.addActionListener(e -> refreshData());
        bottom.add(refreshBtn);
        main.add(bottom, BorderLayout.SOUTH);

        return main;
    }

    private void refreshData() {
        new Thread(() -> {
            Map<String, Integer> stats = statsController.getDashboardStats();
            Map<String, Integer> weekly = statsController.getWeeklyMessageCounts();
            int[] oo = statsController.getOnlineOfflineRatio();
            int[][] heat = statsController.getHourlyActivityHeatmap();
            List<Map<String, Object>> logs = statsController.getRecentLogs();

            // Fill weeklyData array (7 days)
            int[] wd = new int[7];
            int idx = 0;
            for (int v : weekly.values()) {
                if (idx < 7) wd[idx++] = v;
            }

            // Compute heatmap max for scaling
            int maxH = 1;
            for (int[] row : heat) for (int v : row) if (v > maxH) maxH = v;
            final int fMax = maxH;

            SwingUtilities.invokeLater(() -> {
                totalUsersVal.setText(String.format("%,d", stats.getOrDefault("totalUsers", 0)));
                onlineUsersVal.setText(String.format("%,d", stats.getOrDefault("onlineUsers", 0)));
                messagesVal.setText(String.format("%,d", stats.getOrDefault("messagesToday", 0)));
                totalGroupsVal.setText(String.format("%,d", stats.getOrDefault("totalGroups", 0)));

                weeklyData = wd;
                onlineOffline = oo;
                heatmapData = heat;
                heatmapMax = fMax;
                recentLogs = logs;

                if (barChartArea != null) barChartArea.repaint();
                if (pieChartArea != null) pieChartArea.repaint();
                if (heatChartArea != null) heatChartArea.repaint();
                if (logsArea != null) {
                    updateLogsUI();
                }
            });
        }).start();
    }

    private JPanel createStatsCard(String title, JLabel valLbl, String ghostIcon, Color color, int progress) {
        GlassPanel card = new GlassPanel(24) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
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

        valLbl.setFont(new Font("Inter", Font.BOLD, 32));
        valLbl.setForeground(TEXT_MAIN);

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

    private JPanel createLineBarChartPanel() {
        GlassPanel p = new GlassPanel(24);
        p.setLayout(new BorderLayout());
        p.setBorder(new EmptyBorder(25, 25, 25, 25));

        JLabel title = new JLabel("Tin nhắn 7 ngày qua");
        title.setFont(new Font("Inter", Font.BOLD, 18));
        title.setForeground(TEXT_MAIN);
        p.add(title, BorderLayout.NORTH);

        barChartArea = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int width = getWidth();
                int height = getHeight();
                int[] data = weeklyData;
                int max = 1;
                for (int v : data) if (v > max) max = v;
                int barW = 38;
                int gap = (width - (data.length * barW)) / (data.length + 1);

                GeneralPath path = new GeneralPath();
                List<Point> points = new ArrayList<>();

                String[] dayLabels = {"T2","T3","T4","T5","T6","T7","CN"};
                g2.setFont(new Font("Inter", Font.PLAIN, 11));

                for (int i = 0; i < data.length; i++) {
                    int barH = (int) (((double) data[i] / max) * (height - 60));
                    int x = gap + (i * (barW + gap));
                    int y = height - 30 - barH;

                    GradientPaint barGp = new GradientPaint(x, y, new Color(239, 68, 68, 180), x, y + barH, new Color(239, 68, 68, 30));
                    g2.setPaint(barGp);
                    g2.fillRoundRect(x, y, barW, barH, 12, 12);

                    g2.setColor(TEXT_SUB);
                    g2.drawString(dayLabels[i % dayLabels.length], x + 8, height - 10);
                    g2.drawString(String.valueOf(data[i]), x + 8, y - 4);

                    points.add(new Point(x + barW / 2, y));
                }

                if (points.size() > 1) {
                    g2.setColor(ACCENT_RED);
                    g2.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    path.moveTo(points.get(0).x, points.get(0).y);
                    for (int i = 0; i < points.size() - 1; i++) {
                        Point p1 = points.get(i), p2 = points.get(i + 1);
                        int ctrlX1 = p1.x + (p2.x - p1.x) / 2;
                        path.curveTo(ctrlX1, p1.y, ctrlX1, p2.y, p2.x, p2.y);
                    }
                    g2.draw(path);
                    for (Point pt : points) {
                        g2.setColor(Color.WHITE);
                        g2.fillOval(pt.x - 6, pt.y - 6, 12, 12);
                        g2.setColor(ACCENT_RED);
                        g2.setStroke(new BasicStroke(2));
                        g2.drawOval(pt.x - 6, pt.y - 6, 12, 12);
                    }
                }
            }
        };
        barChartArea.setOpaque(false);
        barChartArea.setPreferredSize(new Dimension(400, 300));
        p.add(barChartArea, BorderLayout.CENTER);
        return p;
    }

    private JPanel create3DPieChartPanel() {
        GlassPanel p = new GlassPanel(24);
        p.setLayout(new BorderLayout());
        p.setBorder(new EmptyBorder(25, 25, 25, 25));

        JLabel title2 = new JLabel("Trạng thái Hoạt động");
        title2.setFont(new Font("Inter", Font.BOLD, 18));
        title2.setForeground(TEXT_MAIN);
        p.add(title2, BorderLayout.NORTH);

        pieChartArea = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int total = onlineOffline[0] + onlineOffline[1];
                if (total == 0) total = 1;
                double onlinePct = (double) onlineOffline[0] / total;
                int onlineAngle = (int) Math.round(onlinePct * 360);
                int offlineAngle = 360 - onlineAngle;

                int w = 220, h = 140;
                int x = (getWidth() - w) / 2;
                int y = (getHeight() - h) / 2 - 20;
                int depth = 28;

                Color purpleTop = Color.decode("#8B5CF6");
                Color redTop    = Color.decode("#EF4444");

                for (int i = depth; i > 0; i--) {
                    g2.setColor(new Color(100, 60, 200, 150));
                    g2.fill(new Arc2D.Double(x, y + i, w, h, 0, onlineAngle, Arc2D.PIE));
                    g2.setColor(new Color(180, 40, 40, 150));
                    g2.fill(new Arc2D.Double(x, y + i, w, h, onlineAngle, offlineAngle, Arc2D.PIE));
                }
                g2.setColor(purpleTop);
                g2.fill(new Arc2D.Double(x, y, w, h, 0, onlineAngle, Arc2D.PIE));
                g2.setColor(redTop);
                g2.fill(new Arc2D.Double(x, y, w, h, onlineAngle, offlineAngle, Arc2D.PIE));

                g2.setFont(new Font("Inter", Font.BOLD, 14));
                g2.setColor(purpleTop);
                g2.fillRoundRect(x - 10, y + 175, 12, 12, 4, 4);
                g2.setColor(TEXT_MAIN);
                g2.drawString(String.format("Online (%d%%)", (int)(onlinePct*100)), x + 10, y + 186);
                g2.setColor(redTop);
                g2.fillRoundRect(x + 120, y + 175, 12, 12, 4, 4);
                g2.setColor(TEXT_MAIN);
                g2.drawString(String.format("Offline (%d%%)", (int)((1-onlinePct)*100)), x + 140, y + 186);
                g2.dispose();
            }
        };
        pieChartArea.setOpaque(false);
        pieChartArea.setPreferredSize(new Dimension(400, 300));
        p.add(pieChartArea, BorderLayout.CENTER);
        return p;
    }

    private JPanel createHeatmapPanel() {
        GlassPanel p = new GlassPanel(24);
        p.setLayout(new BorderLayout());
        p.setBorder(new EmptyBorder(25, 25, 25, 25));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 300));
        p.setPreferredSize(new Dimension(800, 300));

        JLabel titleH = new JLabel("Tần suất hoạt động theo giờ (Heatmap)");
        titleH.setFont(new Font("Inter", Font.BOLD, 18));
        titleH.setForeground(TEXT_MAIN);
        p.add(titleH, BorderLayout.NORTH);

        heatChartArea = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth(), h = getHeight();
                int padX = 40, padY = 20;
                int cols = 24, rows = 7;
                int cellW = (w - padX) / cols;
                int cellH = (h - padY) / rows;

                // 0=Sun,1=Mon,...,6=Sat (MySQL order)
                String[] days = {"CN", "T2", "T3", "T4", "T5", "T6", "T7"};
                g2.setFont(new Font("Inter", Font.PLAIN, 12));

                for (int r = 0; r < rows; r++) {
                    g2.setColor(TEXT_SUB);
                    g2.drawString(days[r], 0, padY + r * cellH + cellH / 2 + 5);
                    for (int c = 0; c < cols; c++) {
                        int count = heatmapData[r][c];
                        double intensity = (double) count / heatmapMax;
                        g2.setColor(new Color(37, 99, 235, Math.max(20, (int)(intensity * 240))));
                        g2.fillRoundRect(padX + c * cellW + 2, padY + r * cellH + 2, cellW - 4, cellH - 4, 6, 6);
                    }
                }
                g2.setColor(TEXT_SUB);
                for (int c = 0; c <= cols; c += 4)
                    g2.drawString(c + "h", padX + c * cellW, h - 2);
                g2.dispose();
            }
        };
        heatChartArea.setOpaque(false);
        p.add(heatChartArea, BorderLayout.CENTER);
        return p;
    }

    private JPanel createLogsTablePanel() {
        GlassPanel p = new GlassPanel(24);
        p.setLayout(new BorderLayout());
        p.setBorder(new EmptyBorder(25, 25, 25, 25));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 450));
        p.setPreferredSize(new Dimension(800, 400));

        JLabel title = new JLabel("Nhật ký hoạt động hệ thống (Live Logs)");
        title.setFont(new Font("Inter", Font.BOLD, 18));
        title.setForeground(TEXT_MAIN);
        p.add(title, BorderLayout.NORTH);

        logsArea = new JPanel();
        logsArea.setLayout(new BoxLayout(logsArea, BoxLayout.Y_AXIS));
        logsArea.setOpaque(false);

        JScrollPane scroll = new JScrollPane(logsArea);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(null);
        p.add(scroll, BorderLayout.CENTER);

        return p;
    }

    private void updateLogsUI() {
        logsArea.removeAll();
        // Header
        JPanel header = new JPanel(new GridLayout(1, 4));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(10, 10, 10, 10));
        String[] cols = {"Thời gian", "Người dùng", "Hành động", "Chi tiết"};
        for (String c : cols) {
            JLabel l = new JLabel(c);
            l.setFont(new Font("Inter", Font.BOLD, 13));
            l.setForeground(TEXT_SUB);
            header.add(l);
        }
        logsArea.add(header);
        logsArea.add(new JSeparator());

        for (Map<String, Object> log : recentLogs) {
            JPanel row = new JPanel(new GridLayout(1, 4));
            row.setOpaque(false);
            row.setBorder(new EmptyBorder(12, 10, 12, 10));
            
            JLabel time = new JLabel(log.get("time").toString().substring(11, 19));
            JLabel user = new JLabel(log.get("user").toString());
            JLabel action = new JLabel(log.get("action").toString());
            JLabel details = new JLabel(log.get("details").toString());

            time.setFont(new Font("Inter", Font.PLAIN, 13));
            user.setFont(new Font("Inter", Font.BOLD, 13));
            action.setFont(new Font("Inter", Font.BOLD, 13));
            details.setFont(new Font("Inter", Font.PLAIN, 13));

            // Color code actions
            if (action.getText().contains("LOGIN")) action.setForeground(Color.decode("#10B981"));
            else if (action.getText().contains("LIKE")) action.setForeground(Color.decode("#EF4444"));
            else if (action.getText().contains("COMMENT")) action.setForeground(Color.decode("#3B82F6"));
            
            row.add(time);
            row.add(user);
            row.add(action);
            row.add(details);
            
            logsArea.add(row);
            logsArea.add(new JSeparator(JSeparator.HORIZONTAL));
        }
        logsArea.revalidate();
        logsArea.repaint();
    }

    public static class GlassPanel extends JPanel {
        private int radius;

        public GlassPanel(int radius) {
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(GLASS_BG);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g2.setColor(GLASS_BORDER);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.dispose();
        }
    }
}