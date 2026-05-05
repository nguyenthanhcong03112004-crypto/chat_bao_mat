package admin.management;

import com.formdev.flatlaf.FlatClientProperties;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.util.List;
import backend.controller.GroupController;
import backend.model.Group;
import backend.repository.GroupRepository;

public class GroupManagementPanel extends JPanel {

    private static final Color BG_COLOR = Color.decode("#F3F4F6");
    private static final Color PANEL_COLOR = Color.decode("#FFFFFF");
    private static final Color BORDER_COLOR = Color.decode("#E5E7EB");
    private static final Color TEXT_DARK = Color.decode("#1F2937");
    private static final Color TEXT_GRAY = Color.decode("#6B7280");
    private static final Color PRIMARY_COLOR = Color.decode("#3B82F6");
    
    private DefaultTableModel model;
    private GroupController groupController;
    private GroupRepository groupRepo;

    public GroupManagementPanel() {
        setLayout(new BorderLayout(0, 20));
        setBackground(BG_COLOR);
        setBorder(new EmptyBorder(30, 30, 30, 30));

        // Top Header
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);

        JLabel title = new JLabel("Quản lý Nhóm & Kênh Chat");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(TEXT_DARK);
        topBar.add(title, BorderLayout.WEST);

        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
        actionsPanel.setOpaque(false);

        JTextField searchField = new JTextField(20);
        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tìm kiếm nhóm...");
        // Using basic client properties instead of complex styling to avoid
        // compatibility issues
        searchField.putClientProperty("JComponent.roundRect", true);
        searchField.setPreferredSize(new Dimension(250, 40));
        actionsPanel.add(searchField);

        JButton addBtn = new JButton("+ Tạo Nhóm mới");
        addBtn.setBackground(PRIMARY_COLOR);
        addBtn.setForeground(Color.WHITE);
        addBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        addBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        addBtn.putClientProperty("JButton.buttonType", "roundRect");
        addBtn.setPreferredSize(new Dimension(160, 40));
        actionsPanel.add(addBtn);

        topBar.add(actionsPanel, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // DATA TABLE
        String[] columns = { "ID", "Tên nhóm", "Loại", "Thành viên", "Trạng thái", "Hành động" };
        groupController = new GroupController();
        groupRepo = new GroupRepository();
        
        model = new DefaultTableModel(new Object[0][0], columns) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 5;
            }
        };

        loadDataFromDB();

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

    private void loadDataFromDB() {
        List<Group> groups = groupController.getAllGroups();
        model.setRowCount(0);
        if (groups != null) {
            for (Group g : groups) {
                int memberCount = 0;
                try {
                    memberCount = groupRepo.getGroupMembers(g.getId()).size();
                } catch (Exception e) {
                    e.printStackTrace();
                }
                model.addRow(new Object[] {
                        "GRP-" + g.getId(),
                        g.getName(),
                        "Công khai", // Mặc định
                        String.valueOf(memberCount),
                        "Hoạt động",
                        ""
                });
            }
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
            if (value != null && "Hoạt động".equalsIgnoreCase(value.toString())) {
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
        protected JButton editBtn = new JButton("⚙ Cấu hình");
        protected JButton deleteBtn = new JButton("🗑 Xóa");

        public ActionPanel() {
            setLayout(new FlowLayout(FlowLayout.LEFT, 15, 10));
            setOpaque(true);
            editBtn.setForeground(PRIMARY_COLOR);
            editBtn.setContentAreaFilled(false);
            editBtn.setBorderPainted(false);
            editBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            deleteBtn.setForeground(Color.decode("#EF4444"));
            deleteBtn.setContentAreaFilled(false);
            deleteBtn.setBorderPainted(false);
            deleteBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            add(editBtn);
            add(deleteBtn);
        }
    }

    class ActionRenderer extends ActionPanel implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                int row, int column) {
            setBackground(isSelected ? table.getSelectionBackground() : PANEL_COLOR);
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
                    showGroupConfigDialog(row, table);
                }
            });
            panel.deleteBtn.addActionListener(e -> {
                fireEditingStopped();
                int row = table.getSelectedRow();
                if (row != -1) {
                    String groupName = table.getValueAt(row, 1).toString();
                    int confirm = JOptionPane.showConfirmDialog(GroupManagementPanel.this,
                            "Bạn có chắc chắn muốn xóa nhóm " + groupName + "?", "Xác nhận xóa",
                            JOptionPane.YES_NO_OPTION);
                    if (confirm == JOptionPane.YES_OPTION) {
                        ((DefaultTableModel) table.getModel()).removeRow(row);
                        JOptionPane.showMessageDialog(GroupManagementPanel.this, "Đã xóa nhóm " + groupName);
                    }
                }
            });
        }

        @Override
        public Component getTableCellEditorComponent(JTable t, Object v, boolean s, int r, int c) {
            panel.setBackground(t.getSelectionBackground());
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return "";
        }
    }

    private void showGroupConfigDialog(int row, JTable table) {
        String id = table.getValueAt(row, 0).toString();
        String name = table.getValueAt(row, 1).toString();
        String type = table.getValueAt(row, 2).toString();
        String members = table.getValueAt(row, 3).toString();
        String status = table.getValueAt(row, 4).toString();

        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Cấu hình Nhóm (" + members + " thành viên)", true);
        dialog.setSize(450, 550);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(PANEL_COLOR);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PANEL_COLOR);
        header.setBorder(new EmptyBorder(25, 30, 15, 30));

        JPanel titlePanel = new JPanel(new GridLayout(2, 1));
        titlePanel.setOpaque(false);
        JLabel title = new JLabel("Chỉnh sửa Thông tin Nhóm");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        JLabel idLbl = new JLabel("ID: " + id);
        idLbl.setForeground(TEXT_GRAY);
        titlePanel.add(title);
        titlePanel.add(idLbl);

        header.add(titlePanel, BorderLayout.WEST);
        dialog.add(header, BorderLayout.NORTH);

        // Body
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(PANEL_COLOR);
        body.setBorder(new EmptyBorder(10, 30, 20, 30));

        body.add(createInputLabel("Tên Nhóm:"));
        JTextField nameField = new JTextField(name);
        nameField.setPreferredSize(new Dimension(0, 35));
        body.add(nameField);
        body.add(Box.createVerticalStrut(15));

        body.add(createInputLabel("Loại Nhóm:"));
        JComboBox<String> typeBox = new JComboBox<>(new String[] { "Công khai", "Riêng tư" });
        typeBox.setSelectedItem(type);
        body.add(typeBox);
        body.add(Box.createVerticalStrut(15));

        body.add(createInputLabel("Trạng thái:"));
        JComboBox<String> statusBox = new JComboBox<>(new String[] { "Hoạt động", "Tạm khóa", "Lưu trữ" });
        statusBox.setSelectedItem(status);
        body.add(statusBox);
        body.add(Box.createVerticalStrut(15));

        body.add(createInputLabel("Thành viên nhóm:"));
        JPanel memberList = new JPanel();
        memberList.setLayout(new BoxLayout(memberList, BoxLayout.Y_AXIS));
        memberList.setBackground(Color.decode("#F9FAFB"));

        String[] mockMembers = { "Alice Nguyen", "Bob Smith", "Charlie", "Dave" };
        for (String m : mockMembers) {
            JPanel mRow = new JPanel(new BorderLayout());
            mRow.setOpaque(false);
            mRow.setBorder(new EmptyBorder(5, 5, 5, 5));
            mRow.add(new JLabel("👤 " + m), BorderLayout.WEST);
            JButton rem = new JButton("✖");
            rem.setForeground(Color.RED);
            rem.setContentAreaFilled(false);
            rem.setBorderPainted(false);
            rem.addActionListener(e -> {
                memberList.remove(mRow);
                memberList.revalidate();
                memberList.repaint();
            });
            mRow.add(rem, BorderLayout.EAST);
            memberList.add(mRow);
        }
        JScrollPane memScroll = new JScrollPane(memberList);
        memScroll.setPreferredSize(new Dimension(0, 120));
        body.add(memScroll);

        dialog.add(body, BorderLayout.CENTER);

        // Footer
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 20));
        footer.setBackground(PANEL_COLOR);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));

        JButton cancelBtn = new JButton("Hủy");
        cancelBtn.addActionListener(e -> dialog.dispose());

        JButton saveBtn = new JButton("Lưu cấu hình");
        saveBtn.setBackground(PRIMARY_COLOR);
        saveBtn.setForeground(Color.WHITE);
        saveBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        saveBtn.addActionListener(e -> {
            table.setValueAt(nameField.getText(), row, 1);
            table.setValueAt(typeBox.getSelectedItem(), row, 2);
            table.setValueAt(statusBox.getSelectedItem(), row, 4);
            dialog.dispose();
            JOptionPane.showMessageDialog(this, "Đã lưu thông tin cấu hình nhóm!");
        });

        footer.add(cancelBtn);
        footer.add(saveBtn);
        dialog.add(footer, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }

    private JLabel createInputLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lbl.setForeground(TEXT_GRAY);
        lbl.setBorder(new EmptyBorder(0, 0, 5, 0));
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lbl;
    }
}