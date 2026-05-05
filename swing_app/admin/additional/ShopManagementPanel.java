package admin.additional;

import com.formdev.flatlaf.FlatClientProperties;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.util.List;
import backend.controller.ShopController;
import backend.model.ShopItem;
import backend.controller.StatsController;
import java.util.Map;

public class ShopManagementPanel extends JPanel {

    private static final Color BG_COLOR = Color.decode("#F3F4F6");
    private static final Color PANEL_COLOR = Color.decode("#FFFFFF");
    private static final Color TEXT_DARK = Color.decode("#1F2937");
    private static final Color TEXT_GRAY = Color.decode("#6B7280");
    private static final Color BORDER_COLOR = Color.decode("#E5E7EB");
    private static final Color ACCENT_BLUE = Color.decode("#3B82F6");

    private JLabel totalRevenueVal;
    private JLabel todayOrdersVal;
    private JLabel bestSellerVal;
    private JPanel topItemsList;
    private ShopController shopController;
    private StatsController statsController;

    public ShopManagementPanel() {
        this.shopController = new ShopController();
        this.statsController = new StatsController();
        
        setLayout(new BorderLayout(0, 20));
        setBackground(BG_COLOR);
        setBorder(new EmptyBorder(30, 30, 30, 30));

        // Header
        JLabel title = new JLabel("Cửa hàng & Thống kê Doanh thu");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(TEXT_DARK);
        add(title, BorderLayout.NORTH);

        JPanel centerContent = new JPanel();
        centerContent.setLayout(new BoxLayout(centerContent, BoxLayout.Y_AXIS));
        centerContent.setOpaque(false);

        // KPI Grid
        JPanel kpiPanel = new JPanel(new GridLayout(1, 4, 20, 0));
        kpiPanel.setOpaque(false);
        kpiPanel.setPreferredSize(new Dimension(0, 120));
        kpiPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        totalRevenueVal = new JLabel("$0");
        todayOrdersVal = new JLabel("0");
        bestSellerVal = new JLabel("N/A");

        kpiPanel.add(createKpiCard("Tổng doanh thu", totalRevenueVal, "💰", Color.decode("#10B981")));
        kpiPanel.add(createKpiCard("Đơn hàng (Hôm nay)", todayOrdersVal, "📦", Color.decode("#3B82F6")));
        kpiPanel.add(createKpiCard("Vật phẩm trong kho", bestSellerVal, "🔥", Color.decode("#F59E0B")));
        kpiPanel.add(createKpiCard("Tỷ lệ chuyển đổi", new JLabel("8.5%"), "📈", Color.decode("#8B5CF6")));

        centerContent.add(kpiPanel);
        centerContent.add(Box.createVerticalStrut(20));

        // Middle: Chart + Quick Actions
        JPanel middlePanel = new JPanel(new BorderLayout(20, 0));
        middlePanel.setOpaque(false);
        middlePanel.setPreferredSize(new Dimension(0, 320));
        middlePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 320));

        middlePanel.add(createChartPanel(), BorderLayout.CENTER);
        middlePanel.add(createTopItemsPanel(), BorderLayout.EAST);

        centerContent.add(middlePanel);
        centerContent.add(Box.createVerticalStrut(20));

        // Bottom: Inventory & Transactions
        JPanel bottomPanel = new JPanel(new GridLayout(1, 2, 20, 0));
        bottomPanel.setOpaque(false);
        bottomPanel.add(createInventoryTable());
        bottomPanel.add(createTransactionsTable());
        centerContent.add(bottomPanel);

        JScrollPane mainScroll = new JScrollPane(centerContent);
        mainScroll.setBorder(null);
        mainScroll.setOpaque(false);
        mainScroll.getViewport().setOpaque(false);
        mainScroll.getVerticalScrollBar().setUnitIncrement(16);

        // Style scrollbar using FlatLaf
        mainScroll.getVerticalScrollBar().putClientProperty(FlatClientProperties.STYLE,
                "trackArc: 999; width: 6; thumbInsets: 1,1,1,1; thumbArc: 999");

        add(mainScroll, BorderLayout.CENTER);
    }

    private JPanel createKpiCard(String title, JLabel valLbl, String icon, Color iconColor) {
        JPanel card = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(PANEL_COLOR);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.setColor(BORDER_COLOR);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel textPanel = new JPanel(new GridLayout(2, 1, 0, 5));
        textPanel.setOpaque(false);
        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        titleLbl.setForeground(TEXT_GRAY);
        valLbl.setFont(new Font("Segoe UI", Font.BOLD, 22));
        valLbl.setForeground(TEXT_DARK);
        textPanel.add(titleLbl);
        textPanel.add(valLbl);

        JLabel iconLbl = new JLabel(icon);
        iconLbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 32));
        iconLbl.setForeground(iconColor);

        card.add(textPanel, BorderLayout.CENTER);
        card.add(iconLbl, BorderLayout.EAST);
        return card;
    }

    private JPanel createChartPanel() {
        JPanel p = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(PANEL_COLOR);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.setColor(BORDER_COLOR);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel title = new JLabel("Doanh thu 7 ngày gần nhất");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(TEXT_DARK);
        p.add(title, BorderLayout.NORTH);

        JPanel chartArea = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int[] data = { 120, 250, 180, 320, 210, 450, 380 };
                String[] labels = { "T2", "T3", "T4", "T5", "T6", "T7", "CN" };
                int max = 500;

                int w = getWidth();
                int h = getHeight() - 30;
                int barW = 35;
                int gap = (w - (data.length * barW)) / (data.length + 1);

                for (int i = 0; i < data.length; i++) {
                    int barH = (int) (((double) data[i] / max) * h);
                    int x = gap + i * (barW + gap);
                    int y = h - barH + 10;

                    GradientPaint gp = new GradientPaint(x, y, new Color(59, 130, 246, 200), x, y + barH,
                            new Color(59, 130, 246, 50));
                    g2.setPaint(gp);
                    g2.fillRoundRect(x, y, barW, barH, 8, 8);

                    g2.setColor(TEXT_GRAY);
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(labels[i], x + (barW - fm.stringWidth(labels[i])) / 2, h + 28);
                }
                g2.dispose();
            }
        };
        chartArea.setOpaque(false);
        p.add(chartArea, BorderLayout.CENTER);

        return p;
    }

    private JPanel createTopItemsPanel() {
        JPanel p = new JPanel(new BorderLayout(0, 15)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(PANEL_COLOR);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.setColor(BORDER_COLOR);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(20, 20, 20, 20));
        p.setPreferredSize(new Dimension(320, 0));

        JLabel title = new JLabel("Top Bán chạy");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(TEXT_DARK);
        p.add(title, BorderLayout.NORTH);

        topItemsList = new JPanel();
        topItemsList.setLayout(new BoxLayout(topItemsList, BoxLayout.Y_AXIS));
        topItemsList.setOpaque(false);
        
        loadDataFromDB();
        p.add(topItemsList, BorderLayout.CENTER);
        return p;
    }

    private void loadDataFromDB() {
        new Thread(() -> {
            List<ShopItem> items = shopController.getShopItems();
            Map<String, Integer> stats = statsController.getDashboardStats();
            
            SwingUtilities.invokeLater(() -> {
                Map<String, Object> shopStats = statsController.getShopStats();
                double totalRev = (double) shopStats.getOrDefault("totalRevenue", 0.0);
                int todayOrders = (int) shopStats.getOrDefault("todayOrders", 0);
                int inventory = (int) shopStats.getOrDefault("inventoryCount", 0);

                totalRevenueVal.setText("$" + String.format("%.2f", totalRev));
                todayOrdersVal.setText(String.valueOf(todayOrders));
                bestSellerVal.setText(String.valueOf(inventory));
                
                topItemsList.removeAll();
                if (items != null) {
                    for (int i = 0; i < Math.min(items.size(), 4); i++) {
                        ShopItem item = items.get(i);
                        topItemsList.add(createItemRow(item.getName(), "ID: " + item.getId(), item.getIcon()));
                        JSeparator sep = new JSeparator(SwingConstants.HORIZONTAL);
                        sep.setForeground(BORDER_COLOR);
                        topItemsList.add(sep);
                    }
                }
                topItemsList.revalidate();
                topItemsList.repaint();
            });
        }).start();
    }

    private JPanel createItemRow(String name, String subText, String icon) {
        JPanel row = new JPanel(new BorderLayout(15, 0));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(10, 0, 10, 0));

        JLabel ico = new JLabel(icon != null ? icon : "📦");
        ico.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 28));
        row.add(ico, BorderLayout.WEST);

        JPanel textInfo = new JPanel(new GridLayout(2, 1));
        textInfo.setOpaque(false);
        JLabel n = new JLabel(name);
        n.setFont(new Font("Segoe UI", Font.BOLD, 14));
        n.setForeground(TEXT_DARK);
        JLabel sub = new JLabel(subText);
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        sub.setForeground(TEXT_GRAY);
        textInfo.add(n);
        textInfo.add(sub);

        row.add(textInfo, BorderLayout.CENTER);
        return row;
    }

    private JPanel createTransactionsTable() {
        JPanel p = new JPanel(new BorderLayout(0, 15));
        p.setOpaque(false);

        JLabel lbl = new JLabel("Giao dịch gần đây");
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lbl.setForeground(TEXT_DARK);
        p.add(lbl, BorderLayout.NORTH);

        String[] columns = { "Người mua", "Vật phẩm", "Giá", "Thời gian" };
        DefaultTableModel model = new DefaultTableModel(null, columns) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        new Thread(() -> {
            List<Map<String, Object>> history = statsController.getTransactionHistory();
            SwingUtilities.invokeLater(() -> {
                for (Map<String, Object> row : history) {
                    model.addRow(new Object[] {
                        row.get("user"),
                        row.get("item"),
                        "$" + row.get("price"),
                        row.get("time")
                    });
                }
            });
        }).start();

        JTable table = new JTable(model);
        table.setRowHeight(50);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(BORDER_COLOR);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(Color.decode("#EFF6FF"));
        table.setSelectionForeground(TEXT_DARK);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        table.setBorder(BorderFactory.createEmptyBorder());

        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(0, 45));
        header.setBackground(Color.decode("#F9FAFB"));
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setForeground(TEXT_GRAY);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));

        DefaultTableCellRenderer paddingRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row,
                        column);
                label.setBorder(new EmptyBorder(0, 15, 0, 15));
                return label;
            }
        };

        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(paddingRenderer);
        }

        JPanel tableContainer = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(PANEL_COLOR);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.setColor(BORDER_COLOR);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.dispose();
            }
        };
        tableContainer.setOpaque(false);
        tableContainer.setBorder(new EmptyBorder(1, 1, 1, 1));

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        scrollPane.getViewport().setBackground(PANEL_COLOR);
        tableContainer.add(scrollPane, BorderLayout.CENTER);

        p.add(tableContainer, BorderLayout.CENTER);
        return p;
    }

    private JPanel createInventoryTable() {
        JPanel p = new JPanel(new BorderLayout(0, 15));
        p.setOpaque(false);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel lbl = new JLabel("Kho vật phẩm");
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lbl.setForeground(TEXT_DARK);
        header.add(lbl, BorderLayout.WEST);

        JButton addBtn = new JButton("+ Thêm vật phẩm");
        addBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; background: #3B82F6; foreground: #FFFFFF");
        addBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        addBtn.addActionListener(e -> showAddItemDialog());
        header.add(addBtn, BorderLayout.EAST);
        p.add(header, BorderLayout.NORTH);

        String[] columns = { "ID", "Tên", "Giá (Coin)", "Loại", "Hành động" };
        DefaultTableModel model = new DefaultTableModel(new Object[0][0], columns) {
            @Override
            public boolean isCellEditable(int row, int column) { return column == 4; }
        };

        JTable table = new JTable(model);
        table.setRowHeight(50);
        table.getColumnModel().getColumn(4).setCellRenderer(new InventoryActionRenderer());
        table.getColumnModel().getColumn(4).setCellEditor(new InventoryActionEditor(table));

        new Thread(() -> {
            List<ShopItem> items = shopController.getShopItems();
            SwingUtilities.invokeLater(() -> {
                if (items != null) {
                    for (ShopItem item : items) {
                        model.addRow(new Object[]{ item.getId(), item.getName(), item.getPrice(), item.getCategory(), "" });
                    }
                }
            });
        }).start();

        JPanel tableContainer = new JPanel(new BorderLayout());
        tableContainer.setBackground(PANEL_COLOR);
        tableContainer.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1, true));
        tableContainer.add(new JScrollPane(table), BorderLayout.CENTER);
        p.add(tableContainer, BorderLayout.CENTER);
        return p;
    }

    private void showAddItemDialog() {
        String name = JOptionPane.showInputDialog(this, "Tên vật phẩm:");
        if (name == null || name.trim().isEmpty()) return;
        String priceStr = JOptionPane.showInputDialog(this, "Giá (Coin):");
        if (priceStr == null) return;
        try {
            int price = Integer.parseInt(priceStr);
            ShopItem item = new ShopItem();
            item.setName(name);
            item.setPrice(price);
            item.setCategory("Avatar");
            if (shopController.addItem(item)) {
                JOptionPane.showMessageDialog(this, "Thêm thành công!");
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Giá không hợp lệ!");
        }
    }

    class InventoryActionPanel extends JPanel {
        JButton editBtn = new JButton("✏️");
        JButton deleteBtn = new JButton("🗑️");
        public InventoryActionPanel() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 5, 5));
            setOpaque(false);
            editBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            deleteBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            add(editBtn); add(deleteBtn);
        }
    }

    class InventoryActionRenderer extends InventoryActionPanel implements TableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            return this;
        }
    }

    class InventoryActionEditor extends AbstractCellEditor implements TableCellEditor {
        InventoryActionPanel panel = new InventoryActionPanel();
        public InventoryActionEditor(JTable table) {
            panel.deleteBtn.addActionListener(e -> {
                int row = table.getSelectedRow();
                if (row != -1) {
                    int id = (int) table.getValueAt(row, 0);
                    if (shopController.deleteItem(id)) {
                        ((DefaultTableModel)table.getModel()).removeRow(row);
                        fireEditingStopped();
                    }
                }
            });
        }
        @Override public Component getTableCellEditorComponent(JTable t, Object v, boolean s, int r, int c) { return panel; }
        @Override public Object getCellEditorValue() { return ""; }
    }
}