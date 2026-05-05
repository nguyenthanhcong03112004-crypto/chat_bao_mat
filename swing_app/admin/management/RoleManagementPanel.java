package admin.management;

import com.formdev.flatlaf.FlatClientProperties;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import backend.controller.RoleController;

public class RoleManagementPanel extends JPanel {
    private RoleController roleController;
    private DefaultTableModel model;
    private JTable table;

    private static final Color BG_COLOR = Color.decode("#F3F4F6");
    private static final Color PANEL_COLOR = Color.decode("#FFFFFF");
    private static final Color BORDER_COLOR = Color.decode("#E5E7EB");
    private static final Color TEXT_DARK = Color.decode("#1F2937");
    private static final Color TEXT_GRAY = Color.decode("#6B7280");
    private static final Color PRIMARY_COLOR = Color.decode("#3B82F6");

    public RoleManagementPanel() {
        this.roleController = new RoleController();
        setLayout(new BorderLayout(0, 20));
        setBackground(BG_COLOR);
        setBorder(new EmptyBorder(30, 30, 30, 30));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);

        JLabel title = new JLabel("Phân quyền (Roles & Permissions)");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(TEXT_DARK);
        topBar.add(title, BorderLayout.WEST);

        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
        actionsPanel.setOpaque(false);

        JTextField searchField = new JTextField(20);
        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tìm kiếm quản trị viên...");
        searchField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, new JLabel(" 🔍 "));
        searchField.putClientProperty("JComponent.roundRect", true);
        searchField.setPreferredSize(new Dimension(250, 40));
        actionsPanel.add(searchField);

        JButton addBtn = new JButton("+ Thêm Quản trị viên");
        addBtn.setBackground(PRIMARY_COLOR);
        addBtn.setForeground(Color.WHITE);
        addBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        addBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        addBtn.putClientProperty("JButton.buttonType", "roundRect");
        addBtn.setPreferredSize(new Dimension(180, 40));
        actionsPanel.add(addBtn);

        topBar.add(actionsPanel, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // DATA TABLE
        String[] columns = { "ID", "Tên", "Vai trò", "Quyền hạn", "Trạng thái", "Hành động" };
        
        model = new DefaultTableModel(null, columns) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 5;
            }
        };

        refreshRoleTable();

        table = new JTable(model);
        table.setRowHeight(60);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(BORDER_COLOR);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(Color.decode("#EFF6FF"));
        table.setSelectionForeground(TEXT_DARK);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        table.setBorder(BorderFactory.createEmptyBorder());

        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(0, 50));
        header.setBackground(Color.decode("#F9FAFB"));
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setForeground(TEXT_GRAY);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));
        ((DefaultTableCellRenderer) header.getDefaultRenderer()).setHorizontalAlignment(SwingConstants.LEFT);

        table.getColumnModel().getColumn(0).setCellRenderer(new PaddingRenderer());
        table.getColumnModel().getColumn(1).setCellRenderer(new PaddingRenderer());
        table.getColumnModel().getColumn(2).setCellRenderer(new RoleRenderer());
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

    private void refreshRoleTable() {
        model.setRowCount(0);
        List<Object[]> admins = roleController.getAdminsWithRoles();
        for (Object[] row : admins) {
            model.addRow(row);
        }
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

    class RoleRenderer extends JPanel implements TableCellRenderer {
        private JLabel roleLabel;

        public RoleRenderer() {
            setLayout(new FlowLayout(FlowLayout.LEFT, 20, 15));
            setOpaque(true);
            roleLabel = new JLabel() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(getBackground());
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                    super.paintComponent(g);
                }
            };
            roleLabel.setOpaque(false);
            roleLabel.setBorder(new EmptyBorder(4, 12, 4, 12));
            roleLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
            add(roleLabel);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                int row, int column) {
            setBackground(isSelected ? table.getSelectionBackground() : PANEL_COLOR);
            String role = value.toString();
            roleLabel.setText(role);
            if ("Super Admin".equals(role)) {
                roleLabel.setBackground(new Color(220, 38, 38)); // Red
                roleLabel.setForeground(Color.WHITE);
            } else if ("Moderator".equals(role)) {
                roleLabel.setBackground(new Color(59, 130, 246)); // Blue
                roleLabel.setForeground(Color.WHITE);
            } else {
                roleLabel.setBackground(new Color(107, 114, 128)); // Gray
                roleLabel.setForeground(Color.WHITE);
            }
            return this;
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
            if ("Hoạt động".equalsIgnoreCase(value.toString())) {
                statusLabel.setText("● Hoạt động");
                statusLabel.setBackground(new Color(209, 250, 229));
                statusLabel.setForeground(new Color(4, 120, 87));
            } else {
                statusLabel.setText("● Tạm khóa");
                statusLabel.setBackground(new Color(254, 226, 226));
                statusLabel.setForeground(new Color(220, 38, 38));
            }
            return this;
        }
    }

    class ActionPanel extends JPanel {
        protected JButton editBtn = new JButton("✏️ Phân quyền");
        protected JButton lockBtn = new JButton("🔒 Khóa");

        public ActionPanel() {
            setLayout(new FlowLayout(FlowLayout.LEFT, 15, 10));
            setOpaque(true);
            editBtn.setForeground(PRIMARY_COLOR);
            editBtn.setContentAreaFilled(false);
            editBtn.setBorderPainted(false);
            editBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            lockBtn.setForeground(Color.decode("#EF4444"));
            lockBtn.setContentAreaFilled(false);
            lockBtn.setBorderPainted(false);
            lockBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            add(editBtn);
            add(lockBtn);
        }
    }

    class ActionRenderer extends ActionPanel implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                int row, int column) {
            setBackground(isSelected ? table.getSelectionBackground() : PANEL_COLOR);
            String role = (String) table.getValueAt(row, 2);
            if ("Super Admin".equals(role)) {
                editBtn.setVisible(false);
                lockBtn.setVisible(false);
            } else {
                editBtn.setVisible(true);
                lockBtn.setVisible(true);
                String status = (String) table.getValueAt(row, 4);
                if ("Tạm khóa".equals(status)) {
                    lockBtn.setText("🔓 Mở khóa");
                    lockBtn.setForeground(Color.decode("#10B981"));
                } else {
                    lockBtn.setText("🔒 Khóa");
                    lockBtn.setForeground(Color.decode("#EF4444"));
                }
            }
            return this;
        }
    }

    class ActionEditor extends AbstractCellEditor implements TableCellEditor {
        private ActionPanel panel = new ActionPanel();

        public ActionEditor(JTable table) {
            panel.editBtn.addActionListener(e -> {
                fireEditingStopped();
                int row = table.getSelectedRow();
                if (row != -1) {
                    String id = (String) table.getValueAt(row, 0);
                    String name = (String) table.getValueAt(row, 1);
                    String role = (String) table.getValueAt(row, 2);
                    showEditPermissionsDialog(row, id, name, role, table);
                }
            });
            panel.lockBtn.addActionListener(e -> {
                fireEditingStopped();
                int row = table.getSelectedRow();
                String status = (String) table.getValueAt(row, 4);
                if ("Tạm khóa".equals(status)) {
                    table.setValueAt("Hoạt động", row, 4);
                    JOptionPane.showMessageDialog(RoleManagementPanel.this, "Đã mở khóa tài khoản quản trị viên phụ!");
                } else {
                    table.setValueAt("Tạm khóa", row, 4);
                    JOptionPane.showMessageDialog(RoleManagementPanel.this, "Đã khóa tài khoản quản trị viên phụ!");
                }
            });
        }

        @Override
        public Component getTableCellEditorComponent(JTable t, Object value, boolean isSelected, int row, int column) {
            panel.setBackground(t.getSelectionBackground());
            String role = (String) t.getValueAt(row, 2);
            if ("Super Admin".equals(role)) {
                panel.editBtn.setVisible(false);
                panel.lockBtn.setVisible(false);
            } else {
                panel.editBtn.setVisible(true);
                panel.lockBtn.setVisible(true);
                String status = (String) t.getValueAt(row, 4);
                if ("Tạm khóa".equals(status)) {
                    panel.lockBtn.setText("🔓 Mở khóa");
                    panel.lockBtn.setForeground(Color.decode("#10B981"));
                } else {
                    panel.lockBtn.setText("🔒 Khóa");
                    panel.lockBtn.setForeground(Color.decode("#EF4444"));
                }
            }
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return "";
        }
    }

    // --- MISSING METHOD: SHOW EDIT PERMISSIONS DIALOG ---
    private void showEditPermissionsDialog(int row, String id, String name, String role, JTable table) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Phân quyền: " + name, true);
        dialog.setSize(450, 500);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(PANEL_COLOR);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PANEL_COLOR);
        header.setBorder(new EmptyBorder(25, 30, 15, 30));
        
        JLabel title = new JLabel("Chỉnh sửa quyền hạn");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_DARK);
        
        JLabel subTitle = new JLabel("ID: " + id + " | Vai trò: " + role);
        subTitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subTitle.setForeground(TEXT_GRAY);
        
        JPanel titleGroup = new JPanel(new GridLayout(2, 1, 0, 5));
        titleGroup.setOpaque(false);
        titleGroup.add(title);
        titleGroup.add(subTitle);
        header.add(titleGroup, BorderLayout.WEST);
        dialog.add(header, BorderLayout.NORTH);

        // Permissions List
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(PANEL_COLOR);
        body.setBorder(new EmptyBorder(10, 30, 20, 30));

        String[] perms = {
            "Quản lý Người dùng (Thêm/Sửa/Xóa)",
            "Quản lý Bài đăng & Nội dung",
            "Xử lý Báo cáo vi phạm",
            "Xem Hệ thống Logs & Bảo mật",
            "Quản lý Cửa hàng & Vật phẩm",
            "Thiết lập Server & Socket",
            "Gửi Thông báo đẩy (Push Notification)"
        };

        List<JCheckBox> boxes = new ArrayList<>();
        String currentPerms = (String) table.getValueAt(row, 3);

        for (String perm : perms) {
            JCheckBox cb = new JCheckBox(perm);
            cb.setBackground(PANEL_COLOR);
            cb.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            cb.setFocusPainted(false);
            cb.setBorder(new EmptyBorder(8, 0, 8, 0));
            if (currentPerms.toLowerCase().contains(perm.split(" ")[0].toLowerCase())) {
                cb.setSelected(true);
            }
            boxes.add(cb);
            body.add(cb);
        }

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        dialog.add(scroll, BorderLayout.CENTER);

        // Footer Actions
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 20));
        footer.setBackground(PANEL_COLOR);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));

        JButton cancelBtn = new JButton("Hủy");
        cancelBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12; margin: 6,16,6,16");
        cancelBtn.addActionListener(e -> dialog.dispose());

        JButton saveBtn = new JButton("Lưu thay đổi");
        saveBtn.setBackground(PRIMARY_COLOR);
        saveBtn.setForeground(Color.WHITE);
        saveBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        saveBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12; margin: 6,16,6,16");
        saveBtn.addActionListener(e -> {
            StringBuilder sb = new StringBuilder();
            int count = 0;
            for (JCheckBox cb : boxes) {
                if (cb.isSelected()) {
                    if (sb.length() > 0) sb.append(", ");
                    String text = cb.getText().split(" ")[0] + " " + cb.getText().split(" ")[1];
                    sb.append(text.replace("(", ""));
                    count++;
                }
            }
            if (count == perms.length) {
                table.setValueAt("Toàn quyền truy cập", row, 3);
            } else if (count == 0) {
                table.setValueAt("Không có quyền", row, 3);
            } else {
                table.setValueAt(sb.toString(), row, 3);
            }
            dialog.dispose();
            JOptionPane.showMessageDialog(this, "Đã cập nhật quyền hạn cho " + name);
        });

        footer.add(cancelBtn);
        footer.add(saveBtn);
        dialog.add(footer, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }
}