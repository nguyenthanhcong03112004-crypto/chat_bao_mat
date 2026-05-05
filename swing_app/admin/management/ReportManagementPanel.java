package admin.management;

import com.formdev.flatlaf.FlatClientProperties;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import backend.controller.ReportController;
import backend.model.Report;

public class ReportManagementPanel extends JPanel {
    private ReportController reportController;

    private static final Color BG_COLOR = Color.decode("#F3F4F6");
    private static final Color PANEL_COLOR = Color.decode("#FFFFFF");
    private static final Color BORDER_COLOR = Color.decode("#E5E7EB");
    private static final Color TEXT_DARK = Color.decode("#1F2937");
    private static final Color TEXT_GRAY = Color.decode("#6B7280");

    private java.util.List<Object[]> originalDataList;
    private DefaultTableModel model;
    private JTextField searchField;
    private JComboBox<String> statusFilterBox;

    public ReportManagementPanel() {
        this.reportController = new ReportController();
        setLayout(new BorderLayout(0, 20));
        setBackground(BG_COLOR);
        setBorder(new EmptyBorder(30, 30, 30, 30));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);

        JLabel title = new JLabel("Quản lý Báo cáo vi phạm");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(TEXT_DARK);
        topBar.add(title, BorderLayout.WEST);

        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
        actionsPanel.setOpaque(false);

        searchField = new JTextField(20);
        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tìm kiếm báo cáo...");
        searchField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, new JLabel(" 🔍 "));
        searchField.putClientProperty("JComponent.roundRect", true);
        searchField.setPreferredSize(new Dimension(250, 40));
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                filterData();
            }

            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                filterData();
            }

            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                filterData();
            }
        });
        actionsPanel.add(searchField);

        statusFilterBox = new JComboBox<>(new String[] { "Tất cả", "Chờ xử lý", "Đã xử lý" });
        statusFilterBox.putClientProperty("JComponent.roundRect", true);
        statusFilterBox.setPreferredSize(new Dimension(120, 40));
        statusFilterBox.setCursor(new Cursor(Cursor.HAND_CURSOR));
        statusFilterBox.addActionListener(e -> filterData());
        actionsPanel.add(statusFilterBox);

        topBar.add(actionsPanel, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // DATA TABLE
        String[] columns = { "ID", "Bị báo cáo", "Loại", "Lý do", "Trạng thái", "Hành động" };
        originalDataList = new java.util.ArrayList<>();
        
        model = new DefaultTableModel(new Object[0][0], columns) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 5;
            }
        };

        refreshReportData();

        JTable table = new JTable(model);
        table.setRowHeight(60);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(BORDER_COLOR);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(Color.decode("#EFF6FF"));
        table.setSelectionForeground(TEXT_DARK);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        table.setBorder(BorderFactory.createEmptyBorder());

        // Thêm sự kiện Click đúp để xem chi tiết báo cáo
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = table.getSelectedRow();
                    if (row != -1) {
                        String id = table.getValueAt(row, 0).toString();
                        for (Object[] r : originalDataList) {
                            if (r[0].toString().equals(id)) {
                                showReportDetailsDialog(r);
                                break;
                            }
                        }
                    }
                }
            }
        });

        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(0, 50));
        header.setBackground(Color.decode("#F9FAFB"));
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setForeground(TEXT_GRAY);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));
        ((DefaultTableCellRenderer) header.getDefaultRenderer()).setHorizontalAlignment(SwingConstants.LEFT);

        table.getColumnModel().getColumn(0).setCellRenderer(new PaddingRenderer());
        table.getColumnModel().getColumn(1).setCellRenderer(new PaddingRenderer());
        table.getColumnModel().getColumn(2).setCellRenderer(new PaddingRenderer());
        table.getColumnModel().getColumn(3).setCellRenderer(new PaddingRenderer());
        table.getColumnModel().getColumn(4).setCellRenderer(new StatusRenderer());
        table.getColumnModel().getColumn(5).setCellRenderer(new ActionRenderer());
        table.getColumnModel().getColumn(5).setCellEditor(new ActionEditor(table));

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
        scrollPane.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        scrollPane.getViewport().setBackground(PANEL_COLOR);
        tableContainer.add(scrollPane, BorderLayout.CENTER);

        add(tableContainer, BorderLayout.CENTER);
    }

    private void refreshReportData() {
        originalDataList.clear();
        java.util.List<Report> reports = reportController.getAllReports();
        for (Report r : reports) {
            originalDataList.add(new Object[] {
                "RPT-" + String.format("%03d", r.getId()),
                r.getReportedUserName() != null ? r.getReportedUserName() : "N/A",
                r.getTargetType(),
                r.getReason(),
                r.getStatus().equals("pending") ? "Chờ xử lý" : "Đã xử lý",
                ""
            });
        }
        filterData();
    }

    private void filterData() {
        String query = searchField.getText().toLowerCase().trim();
        String selectedStatus = statusFilterBox.getSelectedItem().toString();

        model.setRowCount(0); // Xóa sạch bảng hiện tại
        for (Object[] row : originalDataList) {
            String id = row[0].toString().toLowerCase();
            String target = row[1].toString().toLowerCase();
            String type = row[2].toString().toLowerCase();
            String reason = row[3].toString().toLowerCase();
            String status = row[4].toString();

            boolean matchQuery = id.contains(query) || target.contains(query) || type.contains(query)
                    || reason.contains(query);
            boolean matchStatus = "Tất cả".equals(selectedStatus) || status.equalsIgnoreCase(selectedStatus);

            if (matchQuery && matchStatus) {
                model.addRow(row);
            }
        }
    }

    // --- GIAO DIỆN XEM CHI TIẾT BÁO CÁO (MODAL DIALOG) ---
    private void showReportDetailsDialog(Object[] reportData) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Chi tiết Báo cáo", true);
        dialog.setSize(500, 450);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(PANEL_COLOR);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PANEL_COLOR);
        header.setBorder(new EmptyBorder(20, 25, 15, 25));
        JLabel title = new JLabel("Chi tiết Báo cáo: " + reportData[0]);
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_DARK);
        header.add(title, BorderLayout.WEST);
        dialog.add(header, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(PANEL_COLOR);
        body.setBorder(new EmptyBorder(10, 25, 20, 25));

        body.add(createDetailRow("Bị báo cáo:", reportData[1].toString()));
        body.add(Box.createVerticalStrut(10));
        body.add(createDetailRow("Loại vi phạm:", reportData[2].toString()));
        body.add(Box.createVerticalStrut(10));
        body.add(createDetailRow("Lý do báo cáo:", reportData[3].toString()));
        body.add(Box.createVerticalStrut(10));
        body.add(createDetailRow("Trạng thái:", reportData[4].toString()));
        body.add(Box.createVerticalStrut(20));

        JLabel contentLabel = new JLabel("Nội dung bị báo cáo:");
        contentLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        contentLabel.setForeground(TEXT_DARK);
        contentLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(contentLabel);
        body.add(Box.createVerticalStrut(10));

        // Mô phỏng nội dung vi phạm dựa trên loại (Bài đăng / Bình luận)
        String mockContent = "Bài đăng".equals(reportData[2].toString())
                ? "Đây là nội dung bài đăng giả lập chứa thông tin không phù hợp, ngôn từ thù địch hoặc hình ảnh nhạy cảm..."
                : "Đây là nội dung bình luận giả lập vi phạm quy tắc cộng đồng, mang tính chất spam hoặc bắt nạt...";

        JTextArea contentArea = new JTextArea(mockContent);
        contentArea.setLineWrap(true);
        contentArea.setWrapStyleWord(true);
        contentArea.setEditable(false);
        contentArea.setFont(new Font("Segoe UI", Font.ITALIC, 14));
        contentArea.setBackground(BG_COLOR);
        contentArea.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR),
                new EmptyBorder(12, 12, 12, 12)));
        contentArea.setAlignmentX(Component.LEFT_ALIGNMENT);

        body.add(contentArea);
        dialog.add(body, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 15));
        footer.setBackground(PANEL_COLOR);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));

        JButton closeBtn = new JButton("Đóng");
        closeBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; margin: 6,16,6,16");
        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> dialog.dispose());

        footer.add(closeBtn);
        dialog.add(footer, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }

    private JPanel createDetailRow(String label, String value) {
        JPanel panel = new JPanel(new BorderLayout(10, 0));
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lbl.setForeground(TEXT_GRAY);
        lbl.setPreferredSize(new Dimension(100, 20));

        JLabel val = new JLabel(value);
        val.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        val.setForeground(TEXT_DARK);

        panel.add(lbl, BorderLayout.WEST);
        panel.add(val, BorderLayout.CENTER);
        return panel;
    }

    class PaddingRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row,
                    column);
            label.setBorder(new EmptyBorder(0, 20, 0, 20));
            label.setForeground(TEXT_DARK);
            return label;
        }
    }

    class StatusRenderer extends JPanel implements TableCellRenderer {
        private JLabel statusLabel;

        public StatusRenderer() {
            setLayout(new FlowLayout(FlowLayout.LEFT, 20, 15));
            setOpaque(true);
            statusLabel = new JLabel() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(getBackground());
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                    super.paintComponent(g);
                }
            };
            statusLabel.setOpaque(false);
            statusLabel.setBorder(new EmptyBorder(4, 12, 4, 12));
            statusLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
            add(statusLabel);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                int row, int column) {
            setBackground(isSelected ? table.getSelectionBackground() : PANEL_COLOR);
            if ("Chờ xử lý".equalsIgnoreCase(value.toString())) {
                statusLabel.setText("● Chờ xử lý");
                statusLabel.setBackground(new Color(254, 243, 199));
                statusLabel.setForeground(new Color(217, 119, 6));
            } else {
                statusLabel.setText("● Đã xử lý");
                statusLabel.setBackground(new Color(209, 250, 229));
                statusLabel.setForeground(new Color(4, 120, 87));
            }
            return this;
        }
    }

    class ActionPanel extends JPanel {
        protected JButton approveBtn = new JButton("✅ Cảnh cáo");
        protected JButton rejectBtn = new JButton("❌ Bỏ qua");

        public ActionPanel() {
            setLayout(new FlowLayout(FlowLayout.LEFT, 15, 10));
            setOpaque(true);
            approveBtn.setForeground(Color.decode("#10B981"));
            approveBtn.setContentAreaFilled(false);
            approveBtn.setBorderPainted(false);
            approveBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            rejectBtn.setForeground(Color.decode("#EF4444"));
            rejectBtn.setContentAreaFilled(false);
            rejectBtn.setBorderPainted(false);
            rejectBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            add(approveBtn);
            add(rejectBtn);
        }
    }

    class ActionRenderer extends ActionPanel implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                int row, int column) {
            setBackground(isSelected ? table.getSelectionBackground() : PANEL_COLOR);
            boolean pending = "Chờ xử lý".equalsIgnoreCase((String) table.getValueAt(row, 4));
            approveBtn.setVisible(pending);
            rejectBtn.setVisible(pending);
            return this;
        }
    }

    class ActionEditor extends AbstractCellEditor implements TableCellEditor {
        private ActionPanel panel = new ActionPanel();

        public ActionEditor(JTable table) {
            panel.approveBtn.addActionListener(e -> {
                fireEditingStopped();
                updateStatus(table, "Đã xử lý", "Đã cảnh cáo người dùng!");
            });
            panel.rejectBtn.addActionListener(e -> {
                fireEditingStopped();
                updateStatus(table, "Đã xử lý", "Đã bỏ qua báo cáo!");
            });
        }

        private void updateStatus(JTable table, String newStatus, String message) {
            int row = table.getSelectedRow();
            if (row >= 0) {
                String id = table.getValueAt(row, 0).toString();
                for (Object[] r : originalDataList) {
                    if (r[0].toString().equals(id)) {
                        r[4] = newStatus;
                        break;
                    }
                }
                filterData(); // Cập nhật lại UI sau khi đổi trạng thái (sẽ ẩn dòng nếu đang lọc "Chờ xử lý")
                JOptionPane.showMessageDialog(ReportManagementPanel.this, message);
            }
        }

        @Override
        public Component getTableCellEditorComponent(JTable t, Object value, boolean isSelected, int row, int column) {
            panel.setBackground(t.getSelectionBackground());
            boolean pending = "Chờ xử lý".equalsIgnoreCase((String) t.getValueAt(row, 4));
            panel.approveBtn.setVisible(pending);
            panel.rejectBtn.setVisible(pending);
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return "";
        }
    }
}