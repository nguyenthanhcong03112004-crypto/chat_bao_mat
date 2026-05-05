package admin.management;

import com.formdev.flatlaf.FlatClientProperties;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.awt.dnd.*;
import java.awt.datatransfer.DataFlavor;
import java.util.stream.Collectors;
import java.awt.geom.Ellipse2D;
import backend.controller.UserController;
import backend.model.User;
import java.util.List;

public class UserManagementPanel extends JPanel {

    private static final Color BG_COLOR = Color.decode("#F3F4F6");
    private static final Color PANEL_COLOR = Color.decode("#FFFFFF");
    private static final Color PRIMARY_COLOR = Color.decode("#3B82F6");
    private static final Color BORDER_COLOR = Color.decode("#E5E7EB");
    private static final Color TEXT_DARK = Color.decode("#1F2937");
    private static final Color TEXT_GRAY = Color.decode("#6B7280");

    private JTable table;
    private DefaultTableModel model;
    private java.util.List<Object[]> originalDataList;
    private java.util.List<Object[]> filteredDataList;
    private java.util.List<Object[]> deletedDataList;
    private int currentPage = 1;
    private int rowsPerPage = 5;
    private int totalPages = 1;
    private JLabel pageLabel;
    private JButton prevBtn;
    private JButton nextBtn;
    private JTextField searchField;
    private JComboBox<String> statusFilterBox;
    private UserController userController;

    public UserManagementPanel() {
        setLayout(new BorderLayout(0, 20));
        setBackground(BG_COLOR);
        setBorder(new EmptyBorder(30, 30, 30, 30));

        // 1. TOP HEADER BAR
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);

        JLabel title = new JLabel("Người dùng");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(TEXT_DARK);
        topBar.add(title, BorderLayout.WEST);

        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
        actionsPanel.setOpaque(false);

        // Search Box (Rounded with icon)
        searchField = new JTextField(20);
        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tìm kiếm người dùng...");
        searchField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, new JLabel(" 🔍 "));
        searchField.putClientProperty("JComponent.roundRect", true);
        searchField.setPreferredSize(new Dimension(250, 40));
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                filterData(searchField.getText());
            }

            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                filterData(searchField.getText());
            }

            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                filterData(searchField.getText());
            }
        });
        actionsPanel.add(searchField);

        // Status Filter Box
        statusFilterBox = new JComboBox<>(new String[] { "Tất cả", "Online", "Offline", "Bị chặn" });
        statusFilterBox.putClientProperty("JComponent.roundRect", true);
        statusFilterBox.setPreferredSize(new Dimension(120, 40));
        statusFilterBox.setCursor(new Cursor(Cursor.HAND_CURSOR));
        statusFilterBox.setToolTipText("Lọc theo trạng thái");
        statusFilterBox.addActionListener(e -> filterData(searchField.getText()));
        actionsPanel.add(statusFilterBox);

        // Bulk Delete Button
        JButton bulkDeleteBtn = new JButton("🗑️ Xóa đã chọn");
        bulkDeleteBtn.setBackground(Color.decode("#EF4444")); // Red
        bulkDeleteBtn.setForeground(Color.WHITE);
        bulkDeleteBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        bulkDeleteBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        bulkDeleteBtn.putClientProperty("JButton.buttonType", "roundRect");
        bulkDeleteBtn.setPreferredSize(new Dimension(150, 40));
        bulkDeleteBtn.addActionListener(e -> bulkDeleteSelected());
        actionsPanel.add(bulkDeleteBtn);

        // Export Button
        JButton exportBtn = new JButton("📥 Xuất CSV");
        exportBtn.setBackground(Color.decode("#10B981")); // Emerald green
        exportBtn.setForeground(Color.WHITE);
        exportBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        exportBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        exportBtn.putClientProperty("JButton.buttonType", "roundRect");
        exportBtn.setPreferredSize(new Dimension(150, 40));
        exportBtn.addActionListener(e -> exportToCSV());
        actionsPanel.add(exportBtn);

        // Import Button
        JButton importBtn = new JButton("📤 Nhập CSV");
        importBtn.setBackground(Color.decode("#F59E0B")); // Amber
        importBtn.setForeground(Color.WHITE);
        importBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        importBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        importBtn.putClientProperty("JButton.buttonType", "roundRect");
        importBtn.setPreferredSize(new Dimension(150, 40));
        importBtn.addActionListener(e -> importFromCSV());
        actionsPanel.add(importBtn);

        // Recycle Bin Button
        JButton recycleBinBtn = new JButton("🗑️ Thùng rác");
        recycleBinBtn.setBackground(Color.decode("#64748B")); // Slate 500
        recycleBinBtn.setForeground(Color.WHITE);
        recycleBinBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        recycleBinBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        recycleBinBtn.putClientProperty("JButton.buttonType", "roundRect");
        recycleBinBtn.setPreferredSize(new Dimension(140, 40));
        recycleBinBtn.addActionListener(e -> showRecycleBinDialog());
        actionsPanel.add(recycleBinBtn);

        // Add Button
        JButton addBtn = new JButton("+ Thêm người dùng");
        addBtn.setBackground(PRIMARY_COLOR);
        addBtn.setForeground(Color.WHITE);
        addBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        addBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        addBtn.putClientProperty("JButton.buttonType", "roundRect");
        addBtn.setPreferredSize(new Dimension(180, 40));
        addBtn.addActionListener(e -> showAddUserDialog());
        actionsPanel.add(addBtn);

        topBar.add(actionsPanel, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // 2. DATA TABLE
        String[] columns = { "Chọn", "ID", "Tên người dùng", "Email", "Trang thái", "Hành động" };
        originalDataList = new java.util.ArrayList<>();
        deletedDataList = new java.util.ArrayList<>();
        userController = new UserController();

        model = new DefaultTableModel(new Object[0][0], columns) {
            @Override
            public Class<?> getColumnClass(int columnIndex) {
                if (columnIndex == 0)
                    return Boolean.class; // Kích hoạt Checkbox renderer mặc định của Swing
                return super.getColumnClass(columnIndex);
            }

            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 0 || column == 5; // Cho phép sửa cột Checkbox và nút Hành động
            }
        };

        loadDataFromDB();

        filteredDataList = new java.util.ArrayList<>(originalDataList);
        totalPages = Math.max(1, (int) Math.ceil((double) filteredDataList.size() / rowsPerPage));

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

        // Thêm sự kiện Click đúp để mở giao diện Lịch sử/Hoạt động
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = table.getSelectedRow();
                    if (row != -1) {
                        int actualIndex = (currentPage - 1) * rowsPerPage + row;
                        if (actualIndex >= 0 && actualIndex < filteredDataList.size()) {
                            Object[] userData = filteredDataList.get(actualIndex);
                            showUserDetailsDialog(userData);
                        }
                    }
                }
            }
        });

        // Custom Header
        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(0, 50));
        header.setBackground(Color.decode("#F9FAFB"));
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setForeground(TEXT_GRAY);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));
        ((DefaultTableCellRenderer) header.getDefaultRenderer()).setHorizontalAlignment(SwingConstants.LEFT);

        // Apply custom renderers
        table.getColumnModel().getColumn(0).setMaxWidth(50);
        table.getColumnModel().getColumn(1).setCellRenderer(new PaddingRenderer());
        table.getColumnModel().getColumn(2).setCellRenderer(new AvatarRenderer());
        table.getColumnModel().getColumn(3).setCellRenderer(new PaddingRenderer());
        table.getColumnModel().getColumn(4).setCellRenderer(new StatusRenderer());
        table.getColumnModel().getColumn(5).setCellRenderer(new ActionRenderer());
        table.getColumnModel().getColumn(5).setCellEditor(new ActionEditor());

        // Container Panel (White box with rounded corners)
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

        // 3. PAGINATION PANEL
        JPanel paginationWrapper = new JPanel(new BorderLayout());
        paginationWrapper.setOpaque(false);

        // Left side: Rows per page Combobox
        JPanel leftPagination = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        leftPagination.setOpaque(false);
        JLabel rowsLabel = new JLabel("Hiển thị: ");
        rowsLabel.setForeground(TEXT_DARK);
        leftPagination.add(rowsLabel);

        JComboBox<Integer> rowsPerPageCombo = new JComboBox<>(new Integer[] { 5, 10, 20, 50 });
        rowsPerPageCombo.setSelectedItem(rowsPerPage);
        rowsPerPageCombo.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        rowsPerPageCombo.setCursor(new Cursor(Cursor.HAND_CURSOR));
        rowsPerPageCombo.addActionListener(e -> {
            rowsPerPage = (Integer) rowsPerPageCombo.getSelectedItem();
            loadPage(1); // Trở về trang 1 và tải lại bảng khi thay đổi số dòng
        });
        leftPagination.add(rowsPerPageCombo);
        paginationWrapper.add(leftPagination, BorderLayout.WEST);

        // Right side: Navigation buttons
        JPanel rightPagination = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
        rightPagination.setOpaque(false);

        prevBtn = new JButton("❮ Trước");
        prevBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        prevBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        prevBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        prevBtn.addActionListener(e -> {
            if (currentPage > 1)
                loadPage(currentPage - 1);
        });

        pageLabel = new JLabel("Trang " + currentPage + " / " + totalPages);
        pageLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        pageLabel.setForeground(TEXT_DARK);

        nextBtn = new JButton("Sau ❯");
        nextBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        nextBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        nextBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        nextBtn.addActionListener(e -> {
            if (currentPage < totalPages)
                loadPage(currentPage + 1);
        });

        rightPagination.add(prevBtn);
        rightPagination.add(pageLabel);
        rightPagination.add(nextBtn);

        paginationWrapper.add(rightPagination, BorderLayout.EAST);
        add(paginationWrapper, BorderLayout.SOUTH);

        // Load the first page
        loadPage(1);
        setupDragAndDrop();
    }

    private void setupDragAndDrop() {
        new DropTarget(this, DnDConstants.ACTION_COPY, new DropTargetAdapter() {
            @Override
            public void drop(DropTargetDropEvent dtde) {
                try {
                    dtde.acceptDrop(DnDConstants.ACTION_COPY);
                    @SuppressWarnings("unchecked")
                    java.util.List<java.io.File> files = (java.util.List<java.io.File>) dtde.getTransferable()
                            .getTransferData(DataFlavor.javaFileListFlavor);
                    handleDroppedFiles(files);
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(UserManagementPanel.this,
                            "Lỗi khi xử lý file kéo thả: " + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
    }

    private void loadDataFromDB() {
        List<User> users = userController.getAllUsers();
        originalDataList.clear();
        if (users != null) {
            for (User u : users) {
                originalDataList.add(new Object[] {
                        false,
                        "USR-" + u.getId(),
                        u.getUsername(),
                        u.getEmail(),
                        u.getStatus(),
                        ""
                });
            }
        }
        filteredDataList = new java.util.ArrayList<>(originalDataList);
        totalPages = Math.max(1, (int) Math.ceil((double) filteredDataList.size() / rowsPerPage));
    }

    // Helper Renderer for simple padding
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

    // Renderer for User Avatar + Name Profile distinctness
    class AvatarRenderer extends JPanel implements TableCellRenderer {
        private JLabel avatarLabel, nameLabel;

        public AvatarRenderer() {
            setLayout(new FlowLayout(FlowLayout.LEFT, 15, 10));
            setOpaque(true);
            avatarLabel = new JLabel();
            avatarLabel.setPreferredSize(new Dimension(36, 36));
            nameLabel = new JLabel();
            nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
            nameLabel.setForeground(TEXT_DARK);
            add(avatarLabel);
            add(nameLabel);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                int row, int column) {
            setBackground(isSelected ? table.getSelectionBackground() : PANEL_COLOR);
            String name = value != null ? value.toString() : "";
            nameLabel.setText(name);

            int[] colors = { 0x3B82F6, 0x10B981, 0xF59E0B, 0x8B5CF6, 0xEF4444 };
            Color bgColor = new Color(colors[Math.abs(name.hashCode()) % colors.length]);
            String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();

            avatarLabel.setIcon(new Icon() {
                @Override
                public void paintIcon(Component c, Graphics g, int x, int y) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(bgColor);
                    g2.fill(new Ellipse2D.Double(x, y, 36, 36));
                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 16));
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(initial, x + (36 - fm.stringWidth(initial)) / 2,
                            y + ((36 - fm.getHeight()) / 2) + fm.getAscent());
                    g2.dispose();
                }

                @Override
                public int getIconWidth() {
                    return 36;
                }

                @Override
                public int getIconHeight() {
                    return 36;
                }
            });
            return this;
        }
    }

    // Renderer for Online/Offline Pills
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
            if ("online".equalsIgnoreCase(value.toString())) {
                statusLabel.setText("● online");
                statusLabel.setBackground(new Color(209, 250, 229));
                statusLabel.setForeground(new Color(4, 120, 87));
            } else if ("bị chặn".equalsIgnoreCase(value.toString())) {
                statusLabel.setText("● Bị chặn");
                statusLabel.setBackground(new Color(254, 226, 226));
                statusLabel.setForeground(new Color(220, 38, 38));
            } else {
                statusLabel.setText("● offline");
                statusLabel.setBackground(new Color(243, 244, 246));
                statusLabel.setForeground(new Color(55, 65, 81));
            }
            return this;
        }
    }

    // Base Action Panel with buttons
    class ActionPanel extends JPanel {
        protected JButton editBtn;
        protected JButton deleteBtn;
        protected JButton blockBtn;

        public ActionPanel() {
            setLayout(new FlowLayout(FlowLayout.LEFT, 15, 15));
            setOpaque(true);

            editBtn = new JButton("✏️");
            editBtn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
            editBtn.setContentAreaFilled(false);
            editBtn.setBorderPainted(false);
            editBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            editBtn.setToolTipText("Chỉnh sửa");

            blockBtn = new JButton("⛔");
            blockBtn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
            blockBtn.setContentAreaFilled(false);
            blockBtn.setBorderPainted(false);
            blockBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            blockBtn.setToolTipText("Chặn/Bỏ chặn");

            deleteBtn = new JButton("🗑️");
            deleteBtn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
            deleteBtn.setContentAreaFilled(false);
            deleteBtn.setBorderPainted(false);
            deleteBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            deleteBtn.setToolTipText("Xoá");

            add(editBtn);
            add(blockBtn);
            add(deleteBtn);
        }
    }

    // Renderer for Edit/Delete Actions
    class ActionRenderer extends ActionPanel implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                int row, int column) {
            setBackground(isSelected ? table.getSelectionBackground() : PANEL_COLOR);
            String status = (String) table.getValueAt(row, 4);
            if ("bị chặn".equalsIgnoreCase(status)) {
                blockBtn.setText("✅");
                blockBtn.setToolTipText("Bỏ chặn");
            } else {
                blockBtn.setText("⛔");
                blockBtn.setToolTipText("Chặn");
            }
            return this;
        }
    }

    // Editor for Edit/Delete Actions
    class ActionEditor extends AbstractCellEditor implements TableCellEditor {
        private ActionPanel panel;
        private int currentRow;

        public ActionEditor() {
            panel = new ActionPanel();
            panel.editBtn.addActionListener(e -> {
                fireEditingStopped();
                editUser(currentRow);
            });
            panel.deleteBtn.addActionListener(e -> {
                fireEditingStopped();
                deleteUser(currentRow);
            });
            panel.blockBtn.addActionListener(e -> {
                fireEditingStopped();
                toggleBlockUser(currentRow);
            });
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row,
                int column) {
            this.currentRow = row;
            panel.setBackground(table.getSelectionBackground());
            String status = (String) table.getValueAt(row, 4);
            if ("bị chặn".equalsIgnoreCase(status)) {
                panel.blockBtn.setText("✅");
                panel.blockBtn.setToolTipText("Bỏ chặn");
            } else {
                panel.blockBtn.setText("⛔");
                panel.blockBtn.setToolTipText("Chặn");
            }
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return "";
        }
    }

    private void editUser(int row) {
        int actualIndex = (currentPage - 1) * rowsPerPage + row;
        if (actualIndex >= 0 && actualIndex < filteredDataList.size()) {
            Object[] userData = filteredDataList.get(actualIndex);
            showEditUserDialog(userData);
        }
    }

    private void deleteUser(int row) {
        String userId = (String) model.getValueAt(row, 1);
        String userName = (String) model.getValueAt(row, 2);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Bạn có chắc chắn muốn xoá người dùng " + userName + " (" + userId + ") không?",
                "Xác nhận xoá",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            int actualIndex = (currentPage - 1) * rowsPerPage + row;
            if (actualIndex >= 0 && actualIndex < filteredDataList.size()) {
                Object[] userToDelete = filteredDataList.get(actualIndex);
                deletedDataList.add(userToDelete); // Thêm vào thùng rác
                filteredDataList.remove(actualIndex);
                originalDataList.remove(userToDelete);
                totalPages = (int) Math.ceil((double) filteredDataList.size() / rowsPerPage);
                if (currentPage > totalPages && totalPages > 0) {
                    currentPage = totalPages; // Quay về trang trước nếu trang hiện tại bị rỗng
                }
                loadPage(currentPage);
            }

            JOptionPane.showMessageDialog(this,
                    "Đã xoá người dùng " + userName + " thành công.",
                    "Thành công",
                    JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void toggleBlockUser(int row) {
        int actualIndex = (currentPage - 1) * rowsPerPage + row;
        if (actualIndex >= 0 && actualIndex < filteredDataList.size()) {
            Object[] userData = filteredDataList.get(actualIndex);
            String currentStatus = (String) userData[4];
            String userName = (String) userData[2];

            if ("bị chặn".equalsIgnoreCase(currentStatus)) {
                int confirm = JOptionPane.showConfirmDialog(this,
                        "Bạn có chắc chắn muốn bỏ chặn người dùng " + userName + "?",
                        "Xác nhận bỏ chặn", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    userData[4] = "offline"; // Khôi phục lại trạng thái offline
                    loadPage(currentPage);
                    JOptionPane.showMessageDialog(this, "Đã bỏ chặn người dùng " + userName + ".", "Thành công",
                            JOptionPane.INFORMATION_MESSAGE);
                }
            } else {
                int confirm = JOptionPane.showConfirmDialog(this,
                        "Bạn có chắc chắn muốn chặn người dùng " + userName
                                + "?\nNgười dùng này sẽ bị buộc đăng xuất và không thể truy cập lại.",
                        "Xác nhận chặn", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (confirm == JOptionPane.YES_OPTION) {
                    userData[4] = "bị chặn";
                    loadPage(currentPage);
                    JOptionPane.showMessageDialog(this, "Đã chặn người dùng " + userName + ".", "Thành công",
                            JOptionPane.INFORMATION_MESSAGE);
                }
            }
        }
    }

    private void bulkDeleteSelected() {
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
        java.util.List<Object[]> toDelete = new java.util.ArrayList<>();
        for (Object[] row : filteredDataList) {
            if (row[0] != null && (Boolean) row[0]) {
                toDelete.add(row);
                deletedDataList.add(row); // Thêm vào thùng rác
            }
        }
        if (toDelete.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn ít nhất một người dùng để xóa.", "Thông báo",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Bạn có chắc chắn muốn xóa " + toDelete.size() + " người dùng đã chọn?", "Xác nhận xóa",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            filteredDataList.removeAll(toDelete);
            originalDataList.removeAll(toDelete);
            totalPages = (int) Math.ceil((double) filteredDataList.size() / rowsPerPage);
            if (currentPage > totalPages && totalPages > 0)
                currentPage = totalPages;
            loadPage(currentPage);
            JOptionPane.showMessageDialog(this, "Đã xóa " + toDelete.size() + " người dùng thành công.", "Thành công",
                    JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void filterData(String query) {
        query = query.toLowerCase().trim();
        String selectedStatus = statusFilterBox != null ? statusFilterBox.getSelectedItem().toString().toLowerCase()
                : "tất cả";
        filteredDataList.clear();
        for (Object[] row : originalDataList) {
            String id = row[1].toString().toLowerCase();
            String name = row[2].toString().toLowerCase();
            String email = row[3].toString().toLowerCase();
            String status = row[4].toString().toLowerCase();

            boolean matchQuery = id.contains(query) || name.contains(query) || email.contains(query);
            boolean matchStatus = selectedStatus.equals("tất cả") || status.equals(selectedStatus);

            if (matchQuery && matchStatus) {
                filteredDataList.add(row);
            }
        }
        totalPages = (int) Math.ceil((double) filteredDataList.size() / rowsPerPage);
        if (totalPages == 0)
            totalPages = 1;
        loadPage(1);
    }

    private void loadPage(int page) {
        currentPage = page;
        model.setRowCount(0); // Clear existing rows

        int start = (page - 1) * rowsPerPage;
        int end = Math.min(start + rowsPerPage, filteredDataList.size());

        for (int i = start; i < end; i++) {
            model.addRow(filteredDataList.get(i));
        }

        if (pageLabel != null) {
            totalPages = (int) Math.ceil((double) filteredDataList.size() / rowsPerPage);
            if (totalPages == 0)
                totalPages = 1;
            pageLabel.setText("Trang " + currentPage + " / " + totalPages);
        }
        if (prevBtn != null) {
            prevBtn.setEnabled(currentPage > 1);
        }
        if (nextBtn != null) {
            nextBtn.setEnabled(currentPage < totalPages);
        }
    }

    // --- 4. EXPORT TO CSV FEATURE ---
    private void exportToCSV() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Chọn vị trí lưu file CSV");
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV Files (*.csv)", "csv"));

        if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            java.io.File file = fileChooser.getSelectedFile();
            if (!file.getName().toLowerCase().endsWith(".csv")) {
                file = new java.io.File(file.getAbsolutePath() + ".csv");
            }

            java.io.File finalFile = file;

            // --- TẠO GIAO DIỆN PROGRESS BAR ---
            JDialog progressDialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Đang xử lý...", true);
            progressDialog.setSize(350, 150);
            progressDialog.setLocationRelativeTo(this);
            progressDialog.setLayout(new BorderLayout());
            progressDialog.getContentPane().setBackground(PANEL_COLOR);
            progressDialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);

            JPanel pPanel = new JPanel();
            pPanel.setLayout(new BoxLayout(pPanel, BoxLayout.Y_AXIS));
            pPanel.setOpaque(false);
            pPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

            JLabel pLabel = new JLabel("Đang xuất dữ liệu ra file CSV...");
            pLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
            pLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            pPanel.add(pLabel);
            pPanel.add(Box.createVerticalStrut(15));

            JProgressBar progressBar = new JProgressBar(0, 100);
            progressBar.setStringPainted(true);
            progressBar.setForeground(Color.decode("#10B981"));
            progressBar.setMaximumSize(new Dimension(300, 20));
            pPanel.add(progressBar);

            progressDialog.add(pPanel, BorderLayout.CENTER);

            // --- SWING WORKER CHO TÁC VỤ NỀN ---
            SwingWorker<Void, Integer> worker = new SwingWorker<Void, Integer>() {
                @Override
                protected Void doInBackground() throws Exception {
                    try (java.io.PrintWriter writer = new java.io.PrintWriter(
                            new java.io.OutputStreamWriter(new java.io.FileOutputStream(finalFile),
                                    java.nio.charset.StandardCharsets.UTF_8))) {

                        writer.write('\ufeff'); // BOM cho Excel hiển thị đúng Tiếng Việt (UTF-8)
                        writer.println("ID,Tên người dùng,Email,Trạng thái");

                        int totalRows = filteredDataList.size();
                        for (int i = 0; i < totalRows; i++) {
                            Object[] row = filteredDataList.get(i);
                            writer.printf("%s,%s,%s,%s\n", row[1], row[2], row[3], row[4]);

                            // Giả lập độ trễ nếu file quá nhẹ (để người dùng thấy được progress bar)
                            Thread.sleep(30);

                            int progress = (int) (((i + 1) / (float) totalRows) * 100);
                            publish(progress);
                        }
                    }
                    return null;
                }

                @Override
                protected void process(java.util.List<Integer> chunks) {
                    int latestProgress = chunks.get(chunks.size() - 1);
                    progressBar.setValue(latestProgress);
                }

                @Override
                protected void done() {
                    progressDialog.dispose();
                    try {
                        get(); // Ném ra Exception nếu có lỗi trong quá trình doInBackground
                        JOptionPane.showMessageDialog(UserManagementPanel.this, "Xuất danh sách ra CSV thành công!",
                                "Thành công", JOptionPane.INFORMATION_MESSAGE);
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(UserManagementPanel.this, "Lỗi khi xuất file: " + ex.getMessage(),
                                "Lỗi", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };

            worker.execute();
            progressDialog.setVisible(true); // Hiển thị Modal, luồng EDT tạm dừng tại đây cho đến khi bị dispose()
        }
    }

    // --- 4.5. IMPORT FROM CSV FEATURE ---
    private void importFromCSV() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Chọn file CSV để nhập");
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        fileChooser.setMultiSelectionEnabled(true);

        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            java.io.File[] files = fileChooser.getSelectedFiles();
            int totalImported = 0;
            for (java.io.File file : files) {
                totalImported += processCSVFile(file);
            }
            if (totalImported > 0) {
                filterData(searchField.getText());
                JOptionPane.showMessageDialog(this, "Đã nhập thành công " + totalImported + " người dùng mới!",
                        "Thành công", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this,
                        "Không có người dùng mới nào được nhập (có thể đã tồn tại hoặc file lỗi).", "Thông báo",
                        JOptionPane.INFORMATION_MESSAGE);
            }
        }
    }

    private void handleDroppedFiles(java.util.List<java.io.File> files) {
        java.util.List<java.io.File> csvFiles = files.stream()
                .filter(f -> f.getName().toLowerCase().endsWith(".csv"))
                .collect(Collectors.toList());

        if (csvFiles.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Không có file CSV nào được kéo thả.", "Thông báo",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int totalImported = 0;
        for (java.io.File file : csvFiles) {
            totalImported += processCSVFile(file);
        }

        if (totalImported > 0) {
            filterData(searchField.getText());
            JOptionPane.showMessageDialog(this,
                    "Đã nhập thành công " + totalImported + " người dùng mới từ file kéo thả!",
                    "Thành công", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "Không có người dùng mới nào được nhập từ file kéo thả.", "Thông báo",
                    JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private int processCSVFile(java.io.File file) {
        int importedCount = 0;
        try (java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(
                new java.io.FileInputStream(file), java.nio.charset.StandardCharsets.UTF_8))) {
            String line;
            boolean isFirstLine = true;
            while ((line = br.readLine()) != null) {
                if (isFirstLine) {
                    line = line.replace("\uFEFF", ""); // Remove BOM
                    isFirstLine = false;
                    if (line.toLowerCase().contains("id") && line.toLowerCase().contains("email"))
                        continue;
                }
                String[] parts = line.split(",");
                if (parts.length >= 4) {
                    String id = parts[0].trim();
                    String name = parts[1].trim();
                    String email = parts[2].trim();
                    String status = parts[3].trim();
                    boolean exists = originalDataList.stream().anyMatch(row -> row[1].toString().equals(id));
                    if (!exists) {
                        originalDataList.add(new Object[] { false, id, name, email, status, "" });
                        importedCount++;
                    }
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Lỗi khi đọc file: " + file.getName() + "\n" + ex.getMessage(), "Lỗi",
                    JOptionPane.ERROR_MESSAGE);
        }
        return importedCount;
    }

    // --- 5. ADD USER MODAL DIALOG ---
    private void showAddUserDialog() {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Thêm người dùng mới", true);
        dialog.setSize(420, 480);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(PANEL_COLOR);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(25, 35, 25, 35));

        JLabel title = new JLabel("Thông tin người dùng");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(TEXT_DARK);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        form.add(title);
        form.add(Box.createVerticalStrut(25));

        form.add(createModalLabel("Tên người dùng"));
        JTextField nameField = createModalTextField("Nhập họ và tên...");
        form.add(nameField);
        form.add(Box.createVerticalStrut(15));

        form.add(createModalLabel("Email"));
        JTextField emailField = createModalTextField("Nhập email...");
        form.add(emailField);
        form.add(Box.createVerticalStrut(15));

        form.add(createModalLabel("Trạng thái"));
        JComboBox<String> statusBox = new JComboBox<>(new String[] { "offline", "online", "bị chặn" });
        statusBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        statusBox.putClientProperty(FlatClientProperties.STYLE, "arc: 10; margin: 5,10,5,10");
        // ... (other occurrences will be handled by AllowMultiple:true if exact match)
        statusBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(statusBox);
        form.add(Box.createVerticalStrut(30));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
        buttons.setOpaque(false);
        buttons.setBorder(new EmptyBorder(0, 20, 25, 20));

        JButton cancelBtn = new JButton("Hủy");
        cancelBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        cancelBtn.setPreferredSize(new Dimension(100, 38));
        cancelBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        cancelBtn.addActionListener(e -> dialog.dispose());

        JButton saveBtn = new JButton("Thêm mới");
        saveBtn.setBackground(PRIMARY_COLOR);
        saveBtn.setForeground(Color.WHITE);
        saveBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        saveBtn.setPreferredSize(new Dimension(120, 38));
        saveBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0");
        saveBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        saveBtn.addActionListener(e -> {
            String name = nameField.getText().trim();
            String email = emailField.getText().trim();
            String status = (String) statusBox.getSelectedItem();

            if (name.isEmpty() || email.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Vui lòng nhập đầy đủ thông tin!", "Thiếu thông tin",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }

            // Tự động tạo ID tiếp theo dựa trên số lượng gốc hiện có
            int newIdNum = originalDataList.size() + 1;
            String newId = "USR-" + newIdNum;

            Object[] newUser = { false, newId, name, email, status, "" };
            originalDataList.add(newUser);

            // Áp dụng lại bộ lọc hiện tại để xem user mới có khớp không
            filterData(searchField.getText());

            dialog.dispose();
            JOptionPane.showMessageDialog(this, "Đã thêm người dùng: " + name, "Thành công",
                    JOptionPane.INFORMATION_MESSAGE);
        });

        buttons.add(cancelBtn);
        buttons.add(saveBtn);

        dialog.add(form, BorderLayout.CENTER);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    // --- 6. EDIT USER MODAL DIALOG ---
    private void showEditUserDialog(Object[] userData) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Chỉnh sửa người dùng", true);
        dialog.setSize(420, 480);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(PANEL_COLOR);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(25, 35, 25, 35));

        JLabel title = new JLabel("Chỉnh sửa thông tin");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(TEXT_DARK);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        form.add(title);

        JLabel idLabel = new JLabel("ID: " + userData[1]);
        idLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        idLabel.setForeground(TEXT_GRAY);
        idLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        form.add(idLabel);
        form.add(Box.createVerticalStrut(20));

        form.add(createModalLabel("Tên người dùng"));
        JTextField nameField = createModalTextField("Nhập họ và tên...");
        nameField.setText((String) userData[2]);
        form.add(nameField);
        form.add(Box.createVerticalStrut(15));

        form.add(createModalLabel("Email"));
        JTextField emailField = createModalTextField("Nhập email...");
        emailField.setText((String) userData[3]);
        form.add(emailField);
        form.add(Box.createVerticalStrut(15));

        form.add(createModalLabel("Trạng thái"));
        JComboBox<String> statusBox = new JComboBox<>(new String[] { "offline", "online", "bị chặn" });
        statusBox.setSelectedItem(userData[4].toString().toLowerCase());
        statusBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        statusBox.putClientProperty(FlatClientProperties.STYLE, "arc: 10; margin: 5,10,5,10");
        // ... (other occurrences will be handled by AllowMultiple:true if exact match)
        statusBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(statusBox);
        form.add(Box.createVerticalStrut(30));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
        buttons.setOpaque(false);
        buttons.setBorder(new EmptyBorder(0, 20, 25, 20));

        JButton cancelBtn = new JButton("Hủy");
        cancelBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        cancelBtn.setPreferredSize(new Dimension(100, 38));
        cancelBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        cancelBtn.addActionListener(e -> dialog.dispose());

        JButton saveBtn = new JButton("Lưu thay đổi");
        saveBtn.setBackground(PRIMARY_COLOR);
        saveBtn.setForeground(Color.WHITE);
        saveBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        saveBtn.setPreferredSize(new Dimension(120, 38));
        saveBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0");
        saveBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        saveBtn.addActionListener(e -> {
            userData[2] = nameField.getText().trim();
            userData[3] = emailField.getText().trim();
            userData[4] = statusBox.getSelectedItem();
            loadPage(currentPage); // Tải lại bảng để cập nhật dữ liệu hiển thị
            dialog.dispose();
            JOptionPane.showMessageDialog(this, "Đã cập nhật thông tin thành công!", "Thành công",
                    JOptionPane.INFORMATION_MESSAGE);
        });

        buttons.add(cancelBtn);
        buttons.add(saveBtn);

        dialog.add(form, BorderLayout.CENTER);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private JLabel createModalLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lbl.setForeground(TEXT_GRAY);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        lbl.setBorder(new EmptyBorder(0, 0, 5, 0));
        return lbl;
    }

    private JTextField createModalTextField(String placeholder) {
        JTextField tf = new JTextField();
        tf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        tf.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        tf.putClientProperty(FlatClientProperties.STYLE, "arc: 10; margin: 5,10,5,10");
        tf.setAlignmentX(Component.LEFT_ALIGNMENT);
        return tf;
    }

    // --- 7. USER DETAILS / ACTIVITY LOG DIALOG ---
    private void showUserDetailsDialog(Object[] userData) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Chi tiết người dùng", true);
        dialog.setSize(480, 600);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(BG_COLOR);

        // Header Profile
        JPanel header = new JPanel(new BorderLayout(20, 0));
        header.setBackground(PANEL_COLOR);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                new EmptyBorder(25, 30, 25, 30)));

        // Avatar
        String name = (String) userData[2];
        String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
        int[] colors = { 0x3B82F6, 0x10B981, 0xF59E0B, 0x8B5CF6, 0xEF4444 };
        Color bgColor = new Color(colors[Math.abs(name.hashCode()) % colors.length]);

        JLabel avatar = new JLabel(initial, SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bgColor);
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        avatar.setPreferredSize(new Dimension(65, 65));
        avatar.setFont(new Font("Segoe UI", Font.BOLD, 26));
        avatar.setForeground(Color.WHITE);
        header.add(avatar, BorderLayout.WEST);

        // Info
        JPanel infoPanel = new JPanel(new GridLayout(3, 1, 0, 2));
        infoPanel.setOpaque(false);
        JLabel nameLbl = new JLabel(name);
        nameLbl.setFont(new Font("Segoe UI", Font.BOLD, 20));
        nameLbl.setForeground(TEXT_DARK);

        JLabel emailLbl = new JLabel((String) userData[3]);
        emailLbl.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        emailLbl.setForeground(TEXT_GRAY);

        JLabel statusLbl = new JLabel("Trạng thái: " + userData[4]);
        statusLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        statusLbl.setForeground("online".equalsIgnoreCase((String) userData[4]) ? Color.decode("#10B981") : TEXT_GRAY);

        infoPanel.add(nameLbl);
        infoPanel.add(emailLbl);
        infoPanel.add(statusLbl);
        header.add(infoPanel, BorderLayout.CENTER);

        dialog.add(header, BorderLayout.NORTH);

        // Body - Activity Logs (Mock)
        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(25, 30, 25, 30));

        JLabel logTitle = new JLabel("Hoạt động gần đây");
        logTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        logTitle.setBorder(new EmptyBorder(0, 0, 15, 0));
        body.add(logTitle, BorderLayout.NORTH);

        JPanel logList = new JPanel();
        logList.setLayout(new BoxLayout(logList, BoxLayout.Y_AXIS));
        logList.setOpaque(false);

        String[][] mockLogs = {
                { "Hôm nay 14:20", "Đăng nhập vào hệ thống từ IP 192.168.1.45" },
                { "Hôm nay 10:15", "Gửi file tài_liệu_mật.pdf vào nhóm 'Dự án Alpha'" },
                { "Hôm qua 09:30", "Cập nhật thông tin cá nhân (Đổi ảnh đại diện)" },
                { "2 ngày trước", "Tạo nhóm chat mới 'Hội dev C++'" },
                { "3 ngày trước", "Gửi tin nhắn trong nhóm 'DevOps Team'" }
        };

        for (String[] log : mockLogs) {
            JPanel logItemWrapper = new JPanel(new BorderLayout());
            logItemWrapper.setOpaque(false);
            logItemWrapper.setBorder(new EmptyBorder(0, 0, 12, 0));
            logItemWrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, 75));

            JPanel logItem = new JPanel(new BorderLayout(15, 0));
            logItem.setBackground(PANEL_COLOR);
            logItem.setBorder(new EmptyBorder(15, 18, 15, 18));
            logItem.putClientProperty(FlatClientProperties.STYLE, "arc: 16; borderWidth: 1; borderColor: #E5E7EB");

            JLabel time = new JLabel(log[0]);
            time.setFont(new Font("Segoe UI", Font.BOLD, 11));
            time.setForeground(PRIMARY_COLOR);
            time.setPreferredSize(new Dimension(85, 0));

            JLabel action = new JLabel("<html><body style='width: 250px'>" + log[1] + "</body></html>");
            action.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            action.setForeground(TEXT_DARK);

            logItem.add(time, BorderLayout.WEST);
            logItem.add(action, BorderLayout.CENTER);

            logItemWrapper.add(logItem, BorderLayout.CENTER);
            logList.add(logItemWrapper);
        }

        JScrollPane scroll = new JScrollPane(logList);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        body.add(scroll, BorderLayout.CENTER);

        dialog.add(body, BorderLayout.CENTER);

        // Footer
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setBackground(PANEL_COLOR);
        footer.setBorder(new EmptyBorder(12, 20, 12, 20));
        JButton closeBtn = new JButton("Đóng");
        closeBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12; margin: 6,18,6,18; focusWidth: 0");
        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> dialog.dispose());
        footer.add(closeBtn);
        dialog.add(footer, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }

    // --- 8. RECYCLE BIN MODAL DIALOG ---
    private void showRecycleBinDialog() {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Thùng rác", true);
        dialog.setSize(650, 450);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(PANEL_COLOR);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PANEL_COLOR);
        header.setBorder(new EmptyBorder(20, 25, 15, 25));
        JLabel title = new JLabel("🗑️ Thùng rác - Người dùng đã xóa");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_DARK);
        header.add(title, BorderLayout.WEST);
        dialog.add(header, BorderLayout.NORTH);

        String[] columns = { "ID", "Tên người dùng", "Email" };
        DefaultTableModel binModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (Object[] rowData : deletedDataList) {
            binModel.addRow(new Object[] { rowData[1], rowData[2], rowData[3] });
        }

        JTable binTable = new JTable(binModel);
        binTable.setRowHeight(40);
        binTable.setSelectionBackground(Color.decode("#EFF6FF"));
        binTable.setSelectionForeground(TEXT_DARK);
        binTable.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        JScrollPane scroll = new JScrollPane(binTable);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_COLOR));
        scroll.getViewport().setBackground(PANEL_COLOR);

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(0, 25, 10, 25));
        body.add(scroll, BorderLayout.CENTER);
        dialog.add(body, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 15));
        footer.setBackground(PANEL_COLOR);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));

        JButton closeBtn = new JButton("Đóng");
        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12; margin: 6,16,6,16");
        closeBtn.addActionListener(e -> dialog.dispose());

        JButton restoreBtn = new JButton("Khôi phục đã chọn");
        restoreBtn.setBackground(Color.decode("#10B981")); // Emerald
        restoreBtn.setForeground(Color.WHITE);
        restoreBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        restoreBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        restoreBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12; margin: 6,16,6,16");
        restoreBtn.addActionListener(e -> {
            int[] selectedRows = binTable.getSelectedRows();
            if (selectedRows.length == 0) {
                JOptionPane.showMessageDialog(dialog, "Vui lòng chọn người dùng cần khôi phục.", "Cảnh báo",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            for (int i = selectedRows.length - 1; i >= 0; i--) {
                int modelIdx = binTable.convertRowIndexToModel(selectedRows[i]);
                Object[] restoredUser = deletedDataList.remove(modelIdx);
                restoredUser[0] = false; // Bỏ chọn checkbox
                originalDataList.add(restoredUser);
                binModel.removeRow(modelIdx);
            }
            filterData(searchField.getText());
            JOptionPane.showMessageDialog(dialog, "Đã khôi phục " + selectedRows.length + " người dùng!", "Thành công",
                    JOptionPane.INFORMATION_MESSAGE);
            if (deletedDataList.isEmpty()) {
                dialog.dispose();
            }
        });

        footer.add(closeBtn);
        footer.add(restoreBtn);
        dialog.add(footer, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }
}