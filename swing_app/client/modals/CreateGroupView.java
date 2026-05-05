package client.modals;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class CreateGroupView extends JDialog {

    private static final Color BG_COLOR = Color.decode("#F3F4F6");
    private static final Color PANEL_COLOR = Color.decode("#FFFFFF");
    private static final Color PRIMARY_COLOR = Color.decode("#3B82F6");
    private static final Color BORDER_COLOR = Color.decode("#E5E7EB");

    public CreateGroupView(JFrame parent) {
        super(parent, "Tạo nhóm mới", true);
        setSize(450, 600);
        setLocationRelativeTo(parent);
        getContentPane().setBackground(PANEL_COLOR);
        setLayout(new BorderLayout());

        // --- HEADER ---
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PANEL_COLOR);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                new EmptyBorder(15, 20, 15, 20)));

        JLabel title = new JLabel("Tạo Nhóm Chat Mới");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        header.add(title, BorderLayout.WEST);

        JButton closeBtn = new JButton("✖");
        closeBtn.setContentAreaFilled(false);
        closeBtn.setBorderPainted(false);
        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtn.setForeground(Color.GRAY);
        closeBtn.addActionListener(e -> dispose());
        header.add(closeBtn, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);

        // --- BODY ---
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(PANEL_COLOR);
        body.setBorder(new EmptyBorder(20, 20, 20, 20));

        // 1. Tên nhóm
        JLabel nameLbl = new JLabel("TÊN NHÓM");
        nameLbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
        nameLbl.setForeground(Color.GRAY);
        nameLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(nameLbl);
        body.add(Box.createVerticalStrut(8));

        JTextField nameField = new JTextField();
        nameField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập tên nhóm...");
        nameField.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        nameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        nameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(nameField);
        body.add(Box.createVerticalStrut(20));

        // 2. Tìm kiếm thành viên
        JLabel memLbl = new JLabel("THÊM THÀNH VIÊN");
        memLbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
        memLbl.setForeground(Color.GRAY);
        memLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(memLbl);
        body.add(Box.createVerticalStrut(8));

        JTextField searchField = new JTextField();
        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "🔍 Tìm kiếm tên, email...");
        searchField.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        searchField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        searchField.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(searchField);
        body.add(Box.createVerticalStrut(10));

        // 3. Chọn tất cả & Label đếm
        JPanel selectAllPanel = new JPanel(new BorderLayout());
        selectAllPanel.setOpaque(false);
        selectAllPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        selectAllPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

        JLabel countLbl = new JLabel("Đã chọn 0 thành viên");
        countLbl.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        countLbl.setForeground(Color.GRAY);
        selectAllPanel.add(countLbl, BorderLayout.WEST);

        JCheckBox selectAllCb = new JCheckBox("Chọn tất cả");
        selectAllCb.setOpaque(false);
        selectAllCb.setCursor(new Cursor(Cursor.HAND_CURSOR));
        selectAllPanel.add(selectAllCb, BorderLayout.EAST);
        body.add(selectAllPanel);
        body.add(Box.createVerticalStrut(5));

        // 4. Danh sách
        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(PANEL_COLOR);

        List<JCheckBox> checkBoxes = new ArrayList<>();

        Runnable updateCount = () -> {
            int count = 0;
            for (JCheckBox cb : checkBoxes)
                if (cb.isSelected())
                    count++;
            countLbl.setText("Đã chọn " + count + " thành viên");
        };

        selectAllCb.addActionListener(e -> {
            boolean isSelected = selectAllCb.isSelected();
            for (JCheckBox cb : checkBoxes)
                cb.setSelected(isSelected);
            updateCount.run();
        });

        // Data mô phỏng
        String[] users = { "Alice Nguyen", "Bob Smith", "Charlie Tran", "David Le", "Emma Watson" };
        for (String u : users) {
            JPanel item = new JPanel(new BorderLayout(15, 0));
            item.setBackground(PANEL_COLOR);
            item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
            item.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, BG_COLOR),
                    new EmptyBorder(10, 10, 10, 10)));

            JLabel avatar = new JLabel("👤");
            avatar.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 24));
            item.add(avatar, BorderLayout.WEST);

            JPanel info = new JPanel(new GridLayout(2, 1));
            info.setOpaque(false);
            JLabel nameLabel = new JLabel(u);
            nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
            String email = u.toLowerCase().replace(" ", "") + "@example.com";
            JLabel emailLabel = new JLabel(email);
            emailLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            emailLabel.setForeground(Color.GRAY);
            info.add(nameLabel);
            info.add(emailLabel);
            item.add(info, BorderLayout.CENTER);

            JCheckBox cb = new JCheckBox();
            cb.setOpaque(false);
            cb.setCursor(new Cursor(Cursor.HAND_CURSOR));
            cb.addActionListener(e -> {
                updateCount.run();
                // Cập nhật logic Check "Chọn tất cả" ngược lại
                boolean allSelected = true;
                for (JCheckBox check : checkBoxes) {
                    if (!check.isSelected()) {
                        allSelected = false;
                        break;
                    }
                }
                selectAllCb.setSelected(allSelected);
            });
            checkBoxes.add(cb);
            item.add(cb, BorderLayout.EAST);

            // Đính kèm Keyword để tiện search filter
            item.putClientProperty("searchText", (u + " " + email).toLowerCase());
            listPanel.add(item);
        }

        JScrollPane sp = new JScrollPane(listPanel);
        sp.setBorder(BorderFactory.createLineBorder(BORDER_COLOR));
        sp.setAlignmentX(Component.LEFT_ALIGNMENT);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        body.add(sp);

        // Event tìm kiếm thành viên Filter Real-time
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                filter();
            }

            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                filter();
            }

            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                filter();
            }

            private void filter() {
                String kw = searchField.getText().toLowerCase();
                for (Component c : listPanel.getComponents()) {
                    if (c instanceof JPanel) {
                        String text = (String) ((JPanel) c).getClientProperty("searchText");
                        if (text != null)
                            c.setVisible(text.contains(kw));
                    }
                }
                listPanel.revalidate();
                listPanel.repaint();
            }
        });

        add(body, BorderLayout.CENTER);

        // --- FOOTER ---
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 15));
        footer.setBackground(BG_COLOR);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));

        JButton cancelBtn = new JButton("Hủy");
        cancelBtn.setBackground(Color.WHITE);
        cancelBtn.setFocusPainted(false);
        cancelBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        cancelBtn.addActionListener(e -> dispose());

        JButton createBtn = new JButton("Xác nhận tạo");
        createBtn.setBackground(PRIMARY_COLOR);
        createBtn.setForeground(Color.WHITE);
        createBtn.setFocusPainted(false);
        createBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        createBtn.addActionListener(e -> {
            if (nameField.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Vui lòng nhập tên nhóm!", "Lỗi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int count = 0;
            for (JCheckBox cb : checkBoxes)
                if (cb.isSelected())
                    count++;
            if (count == 0) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn ít nhất 1 thành viên!", "Lỗi",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }

            JOptionPane.showMessageDialog(this,
                    "Đã tạo nhóm: " + nameField.getText() + "\nSố lượng: " + count + " thành viên.");
            dispose();
        });

        footer.add(cancelBtn);
        footer.add(createBtn);
        add(footer, BorderLayout.SOUTH);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FlatLightLaf.setup();
            CreateGroupView dialog = new CreateGroupView(null);
            dialog.setVisible(true);
        });
    }
}
