package client.workspace;

import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

public class ChatDashboardView extends JFrame {

    private static final Color BG_COLOR = Color.decode("#F3F4F6");
    private static final Color PANEL_COLOR = Color.decode("#FFFFFF");
    private static final Color PRIMARY_COLOR = Color.decode("#3B82F6");
    private static final Color BORDER_COLOR = Color.decode("#E5E7EB");
    private static final Color TEXT_GRAY = Color.decode("#6B7280");
    private static final Color SUCCESS_COLOR = Color.decode("#10B981");

    public ChatDashboardView() {
        setTitle("SecureMultiChat - Workspace");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);
        UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 14));

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(BG_COLOR);

        // Sidebar, Chat Box, and Details (same as SecureChatApp)
        mainPanel.add(createLeftSidebar(), BorderLayout.WEST);
        mainPanel.add(createChatBox(), BorderLayout.CENTER);
        mainPanel.add(createRightSidebar(), BorderLayout.EAST);

        add(mainPanel);
    }

    private JPanel createLeftSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(320, 0));
        sidebar.setBackground(PANEL_COLOR);
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER_COLOR));

        JPanel searchArea = new JPanel(new BorderLayout());
        searchArea.setBackground(PANEL_COLOR);
        searchArea.setBorder(new EmptyBorder(25, 20, 15, 20));

        JLabel titleLabel = new JLabel("Đoạn chat");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLabel.setBorder(new EmptyBorder(0, 0, 15, 0));
        searchArea.add(titleLabel, BorderLayout.NORTH);

        RoundedPanel searchFieldPanel = new RoundedPanel(12, BG_COLOR);
        searchFieldPanel.setLayout(new BorderLayout());
        JTextField searchField = new JTextField("Tìm kiếm...");
        searchField.setBorder(new EmptyBorder(10, 15, 10, 15));
        searchField.setBackground(BG_COLOR);
        searchFieldPanel.add(searchField, BorderLayout.CENTER);
        searchArea.add(searchFieldPanel, BorderLayout.CENTER);

        sidebar.add(searchArea, BorderLayout.NORTH);

        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(PANEL_COLOR);
        listPanel.add(createChatItem("Dự án Alpha", "Đã gửi tài liệu mã hóa nhé.", true));
        listPanel.add(createChatItem("Nhóm Tech", "Bug server fix xong chưa?", false));

        sidebar.add(new JScrollPane(listPanel), BorderLayout.CENTER);
        return sidebar;
    }

    private JPanel createChatItem(String name, String preview, boolean active) {
        JPanel item = new JPanel(new BorderLayout(15, 0));
        item.setMaximumSize(new Dimension(320, 80));
        item.setBackground(active ? Color.decode("#EFF6FF") : PANEL_COLOR);
        item.setBorder(new EmptyBorder(12, 20, 12, 20));
        item.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JPanel avatar = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(active ? PRIMARY_COLOR : Color.LIGHT_GRAY);
                g2.fillOval(0, 0, 45, 45);

                // Vẽ chữ cái đầu tiên của tên lên Avatar
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 18));
                String initial = name.substring(0, 1).toUpperCase();
                FontMetrics fm = g2.getFontMetrics();
                int x = (45 - fm.stringWidth(initial)) / 2;
                int y = ((45 - fm.getHeight()) / 2) + fm.getAscent();
                g2.drawString(initial, x, y);

                g2.dispose();
            }
        };
        avatar.setPreferredSize(new Dimension(45, 45));
        avatar.setOpaque(false);
        item.add(avatar, BorderLayout.WEST);

        JPanel textPanel = new JPanel(new GridLayout(2, 1));
        textPanel.setOpaque(false);
        JLabel nl = new JLabel(name);
        nl.setFont(new Font("Segoe UI", Font.BOLD, 15));
        JLabel pl = new JLabel(preview);
        pl.setForeground(TEXT_GRAY);
        textPanel.add(nl);
        textPanel.add(pl);
        item.add(textPanel, BorderLayout.CENTER);

        return item;
    }

    private JPanel createChatBox() {
        JPanel chatBox = new JPanel(new BorderLayout());
        chatBox.setBackground(PANEL_COLOR);

        JPanel header = new JPanel(new BorderLayout());
        header.setPreferredSize(new Dimension(0, 72));
        header.setBorder(new EmptyBorder(0, 25, 0, 25));
        header.setBackground(PANEL_COLOR);
        JLabel title = new JLabel("Dự án Alpha");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        header.add(title, BorderLayout.WEST);
        chatBox.add(header, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(BG_COLOR);
        body.setBorder(new EmptyBorder(25, 25, 25, 25));
        body.add(createChatBubble("Chào mọi người!", false));
        body.add(createChatBubble("Hệ thống đã sẵn sàng.", true));
        JScrollPane scrollPane = new JScrollPane(body);
        scrollPane.setBorder(null);
        chatBox.add(scrollPane, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(15, 0));
        footer.setBorder(new EmptyBorder(15, 25, 15, 25));
        footer.setBackground(PANEL_COLOR);
        RoundedPanel input = new RoundedPanel(20, BG_COLOR);
        input.setLayout(new BorderLayout());
        JTextField tf = new JTextField();
        tf.putClientProperty("JTextField.placeholderText", "Nhập tin nhắn...");
        tf.setBorder(new EmptyBorder(10, 20, 10, 20));
        tf.setBackground(BG_COLOR);
        input.add(tf, BorderLayout.CENTER);
        footer.add(input, BorderLayout.CENTER);
        JButton btn = new JButton("Gửi");
        btn.setBackground(PRIMARY_COLOR);
        btn.setForeground(Color.WHITE);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        footer.add(btn, BorderLayout.EAST);
        chatBox.add(footer, BorderLayout.SOUTH);

        // Sự kiện gửi tin nhắn và tự động cuộn xuống
        Runnable sendMessage = () -> {
            String text = tf.getText().trim();
            if (!text.isEmpty()) {
                body.add(Box.createVerticalStrut(10));
                body.add(createChatBubble(text, true));
                body.revalidate();
                body.repaint();
                tf.setText("");
                SwingUtilities.invokeLater(() -> scrollPane.getVerticalScrollBar()
                        .setValue(scrollPane.getVerticalScrollBar().getMaximum()));
            }
        };
        btn.addActionListener(e -> sendMessage.run());
        tf.addActionListener(e -> sendMessage.run());

        return chatBox;
    }

    private JPanel createChatBubble(String text, boolean isSent) {
        JPanel w = new JPanel(new FlowLayout(isSent ? FlowLayout.RIGHT : FlowLayout.LEFT));
        w.setOpaque(false);
        RoundedPanel b = new RoundedPanel(15, isSent ? PRIMARY_COLOR : PANEL_COLOR);
        b.setLayout(new BorderLayout());
        JLabel l = new JLabel("<html><body style='width: 200px'>" + text + "</body></html>");
        l.setForeground(isSent ? Color.WHITE : Color.BLACK);
        l.setBorder(new EmptyBorder(10, 15, 10, 15));
        b.add(l);
        w.add(b);
        return w;
    }

    private JPanel createRightSidebar() {
        JPanel s = new JPanel();
        s.setLayout(new BoxLayout(s, BoxLayout.Y_AXIS));
        s.setPreferredSize(new Dimension(300, 0));
        s.setBackground(PANEL_COLOR);
        s.setBorder(new EmptyBorder(25, 25, 25, 25));
        JLabel t = new JLabel("Bảo mật AES");
        t.setFont(new Font("Segoe UI", Font.BOLD, 16));
        s.add(t);
        s.add(Box.createVerticalStrut(20));
        RoundedPanel box = new RoundedPanel(15, BG_COLOR);
        box.setLayout(new GridLayout(2, 1));
        box.setBorder(new EmptyBorder(15, 15, 15, 15));
        box.add(new JLabel("Key: 0x8A2F..."));
        JLabel st = new JLabel("● Encrypted");
        st.setForeground(SUCCESS_COLOR);
        box.add(st);
        s.add(box);
        return s;
    }

    static class RoundedPanel extends JPanel {
        private int radius;
        private Color bg;

        public RoundedPanel(int r, Color c) {
            this.radius = r;
            this.bg = c;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FlatLightLaf.setup();
            new ChatDashboardView().setVisible(true);
        });
    }
}
