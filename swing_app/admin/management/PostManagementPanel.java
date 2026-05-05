package admin.management;

import com.formdev.flatlaf.FlatClientProperties;
import admin.dashboard.AdminMainFrame;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;

public class PostManagementPanel extends JPanel {

    private static final Color BG_COLOR = Color.decode("#F3F4F6");
    private static final Color PANEL_COLOR = Color.decode("#FFFFFF");
    private static final Color BORDER_COLOR = Color.decode("#E5E7EB");
    private static final Color TEXT_DARK = Color.decode("#1F2937");
    private static final Color TEXT_GRAY = Color.decode("#6B7280");
    private static final Color PRIMARY_COLOR = Color.decode("#3B82F6");
    private static final Color ACCENT_BLUE = Color.decode("#2563EB");
    private backend.controller.PostController postController;
    private DefaultTableModel tableModel;

    public PostManagementPanel() {
        this.postController = new backend.controller.PostController();
        setLayout(new BorderLayout(0, 25));
        setBackground(BG_COLOR);
        setBorder(new EmptyBorder(30, 30, 30, 30));

        // 1. Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Quản lý Bài viết & Thông báo");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(TEXT_DARK);
        header.add(title, BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        // 2. Main Content (Scrollable)
        JPanel scrollContent = new JPanel();
        scrollContent.setLayout(new BoxLayout(scrollContent, BoxLayout.Y_AXIS));
        scrollContent.setOpaque(false);

        // Add Post Creation Box
        scrollContent.add(new PostCreationPanel());
        scrollContent.add(Box.createVerticalStrut(25));

        // Add Trending Posts Section
        scrollContent.add(createTrendingSection());
        scrollContent.add(Box.createVerticalStrut(25));

        // Add Post Table Panel
        scrollContent.add(createPostTablePanel());

        JScrollPane scrollPane = new JScrollPane(scrollContent);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);
    }

    private JPanel createTrendingSection() {
        JPanel panel = new JPanel(new BorderLayout(0, 15));
        panel.setOpaque(false);

        JLabel title = new JLabel("🔥 Bài viết đang được quan tâm");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_DARK);
        panel.add(title, BorderLayout.NORTH);

        JPanel cardsContainer = new JPanel(new GridLayout(1, 3, 20, 0));
        cardsContainer.setOpaque(false);
        cardsContainer.setPreferredSize(new Dimension(0, 140));

        cardsContainer.add(createTrendingCard("Cập nhật bảo mật hệ thống", "12.5k views", "Hệ thống", Color.decode("#10B981")));
        cardsContainer.add(createTrendingCard("Sự kiện hè 2026 sắp diễn ra", "8.2k views", "Sự kiện", Color.decode("#F59E0B")));
        cardsContainer.add(createTrendingCard("Hướng dẫn dùng ví điện tử", "5.1k views", "Hướng dẫn", PRIMARY_COLOR));

        panel.add(cardsContainer, BorderLayout.CENTER);
        panel.setMaximumSize(new Dimension(2000, 180));
        return panel;
    }

    private JPanel createTrendingCard(String title, String views, String tag, Color tagColor) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(PANEL_COLOR);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_COLOR, 1, true),
            new EmptyBorder(15, 20, 15, 20)
        ));
        card.putClientProperty("JComponent.roundRect", true);

        JLabel tagLbl = new JLabel(tag);
        tagLbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
        tagLbl.setForeground(tagColor);
        card.add(tagLbl, BorderLayout.NORTH);

        JLabel titleLbl = new JLabel("<html><body style='width: 150px'>" + title + "</body></html>");
        titleLbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
        titleLbl.setForeground(TEXT_DARK);
        card.add(titleLbl, BorderLayout.CENTER);

        JLabel viewLbl = new JLabel("📊 " + views);
        viewLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        viewLbl.setForeground(TEXT_GRAY);
        card.add(viewLbl, BorderLayout.SOUTH);

        return card;
    }

    private JPanel createPostTablePanel() {
        JPanel container = new JPanel(new BorderLayout(0, 15));
        container.setOpaque(false);

        JLabel subTitle = new JLabel("Danh sách bài viết đã đăng");
        subTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        subTitle.setForeground(TEXT_DARK);
        container.add(subTitle, BorderLayout.NORTH);

        String[] columns = { "ID", "Nội dung", "Loại", "Ngày đăng", "Lượt xem", "Hành động" };
        tableModel = new DefaultTableModel(null, columns) {
            @Override
            public boolean isCellEditable(int row, int column) { return column == 5; }
        };

        refreshPostTable();

        JTable table = new JTable(tableModel);
        table.setRowHeight(65);
        table.setShowVerticalLines(false);
        table.setGridColor(BORDER_COLOR);
        table.setSelectionBackground(Color.decode("#EFF6FF"));
        table.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(0, 45));
        header.setBackground(Color.decode("#F9FAFB"));
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));

        table.getColumnModel().getColumn(5).setCellRenderer(new ActionRenderer());
        table.getColumnModel().getColumn(5).setCellEditor(new ActionEditor(table));

        JPanel tableWrapper = new JPanel(new BorderLayout());
        tableWrapper.setBackground(PANEL_COLOR);
        tableWrapper.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1, true));
        tableWrapper.add(new JScrollPane(table), BorderLayout.CENTER);
        
        container.add(tableWrapper, BorderLayout.CENTER);
        container.setPreferredSize(new Dimension(0, 400));
        container.setMaximumSize(new Dimension(2000, 400));
        
        return container;
    }

    private void refreshPostTable() {
        if (tableModel == null) return;
        tableModel.setRowCount(0);
        new Thread(() -> {
            java.util.List<backend.model.Post> posts = postController.getAllPosts(0); // 0 means admin view
            SwingUtilities.invokeLater(() -> {
                for (backend.model.Post p : posts) {
                    tableModel.addRow(new Object[]{
                        "POST-" + p.getId(),
                        p.getContent(),
                        p.isPinned() ? "Ghim/Thông báo" : "Thường",
                        p.getCreatedAt().toString(),
                        "0", // Mock views for now
                        ""
                    });
                }
            });
        }).start();
    }

    // Inner Class: Post Creation Box
    class PostCreationPanel extends JPanel {
        public PostCreationPanel() {
            setOpaque(false);
            setLayout(new BorderLayout(15, 15));
            setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(20, 25, 20, 25)
            ));
            setBackground(PANEL_COLOR);
            setMaximumSize(new Dimension(2000, 200));

            JPanel inputRow = new JPanel(new BorderLayout(15, 0));
            inputRow.setOpaque(false);

            JPanel avatar = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(ACCENT_BLUE);
                    g2.fillOval(0, 0, getWidth(), getHeight());
                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 18));
                    g2.drawString("A", 15, 30);
                    g2.dispose();
                }
            };
            avatar.setPreferredSize(new Dimension(45, 45));
            inputRow.add(avatar, BorderLayout.WEST);

            JTextArea postInput = new JTextArea(2, 20);
            postInput.setLineWrap(true);
            postInput.setWrapStyleWord(true);
            postInput.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            postInput.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Thông báo cho toàn thể người dùng...");
            postInput.putClientProperty("JComponent.roundRect", true);
            postInput.setBackground(Color.decode("#F1F5F9"));
            postInput.setBorder(new EmptyBorder(10, 15, 10, 15));

            JScrollPane scrollInput = new JScrollPane(postInput);
            scrollInput.setBorder(null);
            scrollInput.setOpaque(false);
            scrollInput.getViewport().setOpaque(false);
            inputRow.add(scrollInput, BorderLayout.CENTER);
            add(inputRow, BorderLayout.NORTH);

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
            privacy.putClientProperty("JComponent.roundRect", true);
            rightActions.add(privacy);

            JButton postBtn = new JButton("Đăng Bài & Ghim") {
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
            postBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
            postBtn.setContentAreaFilled(false);
            postBtn.setBorder(new EmptyBorder(8, 20, 8, 20));
            postBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            postBtn.addActionListener(e -> {
                String message = postInput.getText().trim();
                if (!message.isEmpty()) {
                    if (postController.createPost(1, message, "text", null, "public", true)) { // Admin ID = 1
                        postInput.setText("");
                        
                        // Send Real-time Socket Notification
                        Window parentWindow = SwingUtilities.getWindowAncestor(this);
                        if (parentWindow instanceof AdminMainFrame) {
                            ((AdminMainFrame) parentWindow).sendPushNotification("ADMIN: " + message);
                        }
                        
                        JOptionPane.showMessageDialog(this, "Đã gửi thông báo và ghim bài thành công!", "Thành công", JOptionPane.INFORMATION_MESSAGE);
                        refreshPostTable();
                    }
                }
            });
            rightActions.add(postBtn);
            actionsRow.add(rightActions, BorderLayout.EAST);
            add(actionsRow, BorderLayout.SOUTH);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(PANEL_COLOR);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
            g2.dispose();
        }
    }

    class ActionPanel extends JPanel {
        JButton editBtn = new JButton("✏️ Sửa");
        JButton pinBtn = new JButton("📌 Ghim");
        JButton deleteBtn = new JButton("🗑 Xóa");
        public ActionPanel() {
            setLayout(new FlowLayout(FlowLayout.LEFT, 10, 10));
            setOpaque(false);
            editBtn.setForeground(PRIMARY_COLOR); pinBtn.setForeground(Color.decode("#10B981")); deleteBtn.setForeground(Color.decode("#EF4444"));
            editBtn.setContentAreaFilled(false); editBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            pinBtn.setContentAreaFilled(false); pinBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            deleteBtn.setContentAreaFilled(false); deleteBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            add(editBtn); add(pinBtn); add(deleteBtn);
        }
    }

    class ActionRenderer extends ActionPanel implements TableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            setBackground(s ? t.getSelectionBackground() : PANEL_COLOR);
            return this;
        }
    }

    class ActionEditor extends AbstractCellEditor implements TableCellEditor {
        ActionPanel panel = new ActionPanel();
        public ActionEditor(JTable table) {
            panel.editBtn.addActionListener(e -> {
                fireEditingStopped();
                int row = table.getSelectedRow();
                if (row != -1) {
                    showEditPostDialog(row, table);
                }
            });
            panel.pinBtn.addActionListener(e -> {
                fireEditingStopped();
                JOptionPane.showMessageDialog(table, "Đã cập nhật trạng thái ghim bài viết!");
            });
            panel.deleteBtn.addActionListener(e -> {
                fireEditingStopped();
                int row = table.getSelectedRow();
                if (row == -1) return;
                int confirm = JOptionPane.showConfirmDialog(table, "Bạn có chắc chắn muốn xóa bài viết này?", "Xác nhận", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    String idStr = table.getValueAt(row, 0).toString().replace("POST-", "");
                    int id = Integer.parseInt(idStr);
                    if (postController.deletePost(id)) {
                        refreshPostTable();
                        JOptionPane.showMessageDialog(table, "Đã xóa bài viết thành công!");
                    }
                }
            });
        }
        @Override public Component getTableCellEditorComponent(JTable t, Object v, boolean s, int r, int c) { return panel; }
        @Override public Object getCellEditorValue() { return ""; }
    }

    private void showEditPostDialog(int row, JTable table) {
        String id = table.getValueAt(row, 0).toString();
        String content = table.getValueAt(row, 1).toString();
        String type = table.getValueAt(row, 2).toString();

        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Chỉnh sửa Bài viết", true);
        dialog.setSize(500, 450);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(PANEL_COLOR);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PANEL_COLOR);
        header.setBorder(new EmptyBorder(20, 25, 10, 25));
        JLabel title = new JLabel("Cấu hình Bài viết");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        header.add(title, BorderLayout.WEST);
        JLabel idLbl = new JLabel("ID: " + id);
        idLbl.setForeground(TEXT_GRAY);
        header.add(idLbl, BorderLayout.EAST);
        dialog.add(header, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(PANEL_COLOR);
        body.setBorder(new EmptyBorder(10, 25, 20, 25));

        body.add(new JLabel("Nội dung bài viết:"));
        JTextArea area = new JTextArea(content, 6, 20);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        area.setBackground(Color.decode("#F8FAFC"));
        area.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_COLOR),
            new EmptyBorder(10, 10, 10, 10)
        ));
        body.add(new JScrollPane(area));
        body.add(Box.createVerticalStrut(20));

        body.add(new JLabel("Loại bài viết:"));
        JComboBox<String> typeBox = new JComboBox<>(new String[] { "Thông báo", "Hệ thống", "Khuyến mãi", "Sự kiện" });
        typeBox.setSelectedItem(type);
        typeBox.putClientProperty("JComponent.roundRect", true);
        body.add(typeBox);

        dialog.add(body, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 15));
        footer.setBackground(PANEL_COLOR);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));

        JButton cancel = new JButton("Hủy");
        cancel.addActionListener(e -> dialog.dispose());

        JButton save = new JButton("Lưu thay đổi");
        save.setBackground(PRIMARY_COLOR);
        save.setForeground(Color.WHITE);
        save.setFont(new Font("Segoe UI", Font.BOLD, 13));
        save.addActionListener(e -> {
            table.setValueAt(area.getText(), row, 1);
            table.setValueAt(typeBox.getSelectedItem(), row, 2);
            dialog.dispose();
            JOptionPane.showMessageDialog(this, "Đã cập nhật bài viết thành công!");
        });

        footer.add(cancel);
        footer.add(save);
        dialog.add(footer, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }
}
