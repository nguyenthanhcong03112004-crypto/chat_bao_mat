package client.workspace;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.themes.FlatMacLightLaf;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class MainChatDashboard extends JFrame {

    private static final Color BG_COLOR = Color.decode("#F3F4F6");
    private static final Color PANEL_COLOR = Color.decode("#FFFFFF");
    private static final Color PRIMARY_COLOR = Color.decode("#3B82F6");

    public MainChatDashboard() {
        setTitle("SecureMultiChat");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);

        JPanel main = new JPanel(new BorderLayout());
        main.add(createLeftSidebar(), BorderLayout.WEST);
        main.add(createChatArea(), BorderLayout.CENTER);
        main.add(createRightDetails(), BorderLayout.EAST);
        add(main);
    }

    private JPanel createLeftSidebar() {
        JPanel s = new JPanel(new BorderLayout());
        s.setPreferredSize(new Dimension(300, 0));
        s.setBackground(PANEL_COLOR);
        s.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Color.decode("#E5E7EB")));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setBorder(new EmptyBorder(20, 20, 10, 20));
        top.setOpaque(false);

        JTextField search = new JTextField();
        search.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tìm kiếm...");
        search.putClientProperty(FlatClientProperties.STYLE, "arc: 12");
        top.add(search);
        top.add(Box.createVerticalStrut(10));

        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        tools.setOpaque(false);
        JButton newMsg = new JButton("📝"); newMsg.setToolTipText("Tin nhắn mới");
        JButton newGrp = new JButton("👥"); newGrp.setToolTipText("Tạo nhóm");
        tools.add(newMsg); tools.add(newGrp);
        top.add(tools);
        s.add(top, BorderLayout.NORTH);

        // Sidebar Bottom: Logout
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(10, 20, 20, 20));
        JButton logout = new JButton("Đăng xuất");
        logout.addActionListener(e -> {
            dispose();
            core.MainApplication.showLogin();
        });
        bottom.add(logout, BorderLayout.CENTER);
        s.add(bottom, BorderLayout.SOUTH);

        return s;
    }

    private JPanel createChatArea() {
        JPanel area = new JPanel(new BorderLayout());
        area.setBackground(BG_COLOR);

        // Header (Skip for brevity, keep as before)
        
        // Body (Skip for brevity, keep as before)

        // FOOTER (Redesigned)
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(BG_COLOR);
        footer.setBorder(new EmptyBorder(15, 25, 15, 25));

        JPanel roundedInput = new JPanel(new BorderLayout(10, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2.dispose();
            }
        };
        roundedInput.setOpaque(false);
        roundedInput.setBorder(new EmptyBorder(5, 15, 5, 15));

        JButton attach = new JButton("📎"); attach.setBorder(null); attach.setContentAreaFilled(false);
        JTextField tf = new JTextField(); tf.setBorder(null);
        JButton emoji = new JButton("😊"); emoji.setBorder(null); emoji.setContentAreaFilled(false);

        // AI Smart Compose Context Menu
        JPopupMenu aiMenu = new JPopupMenu();
        JMenuItem fixSpelling = new JMenuItem("✨ Sửa lỗi chính tả");
        JMenuItem professional = new JMenuItem("✨ Viết chuyên nghiệp");
        JMenuItem concise = new JMenuItem("✨ Viết ngắn gọn");
        
        concise.addActionListener(e -> {
            String selected = tf.getSelectedText();
            if (selected == null) selected = tf.getText();
            final String finalSelected = selected;
            new Thread(() -> {
                String result = LLMClientService.getAIResponse("Hãy tóm tắt đoạn văn sau cực kỳ ngắn gọn, chỉ trả về kết quả: " + finalSelected);
                SwingUtilities.invokeLater(() -> {
                    if (tf.getSelectedText() != null) tf.replaceSelection(result);
                    else tf.setText(result);
                });
            }).start();
        });
        
        fixSpelling.addActionListener(e -> {
            String selected = tf.getSelectedText();
            if (selected == null) selected = tf.getText();
            final String finalSelected = selected;
            new Thread(() -> {
                String result = LLMClientService.getAIResponse("Hãy sửa lỗi chính tả và ngữ pháp cho đoạn văn sau, chỉ trả về kết quả đã sửa: " + finalSelected);
                SwingUtilities.invokeLater(() -> {
                    if (tf.getSelectedText() != null) tf.replaceSelection(result);
                    else tf.setText(result);
                });
            }).start();
        });

        professional.addActionListener(e -> {
            String selected = tf.getSelectedText();
            if (selected == null) selected = tf.getText();
            final String finalSelected = selected;
            new Thread(() -> {
                String result = LLMClientService.getAIResponse("Hãy viết lại đoạn văn sau theo phong cách chuyên nghiệp, lịch sự, chỉ trả về kết quả: " + finalSelected);
                SwingUtilities.invokeLater(() -> {
                    if (tf.getSelectedText() != null) tf.replaceSelection(result);
                    else tf.setText(result);
                });
            }).start();
        });
        
        aiMenu.add(fixSpelling);
        aiMenu.add(professional);
        aiMenu.add(concise);
        tf.setComponentPopupMenu(aiMenu);
        
        roundedInput.add(attach, BorderLayout.WEST);
        roundedInput.add(tf, BorderLayout.CENTER);
        roundedInput.add(emoji, BorderLayout.EAST);

        footer.add(roundedInput, BorderLayout.CENTER);
        
        JButton send = new JButton("Gửi");
        send.setBackground(PRIMARY_COLOR);
        send.setForeground(Color.WHITE);
        send.putClientProperty(FlatClientProperties.STYLE, "arc: 12");
        footer.add(send, BorderLayout.EAST);

        area.add(footer, BorderLayout.SOUTH);
        return area;
    }

    private JPanel createRightDetails() {
        JPanel d = new JPanel();
        d.setLayout(new BoxLayout(d, BoxLayout.Y_AXIS));
        d.setPreferredSize(new Dimension(280, 0));
        d.setBackground(PANEL_COLOR);
        d.setBorder(new EmptyBorder(25, 20, 25, 20));

        d.add(new JLabel("Thành viên"));
        d.add(new JButton("+ Thêm thành viên"));
        d.add(Box.createVerticalStrut(30));

        d.add(new JLabel("File phương tiện"));
        JPanel grid = new JPanel(new GridLayout(2, 3, 5, 5));
        for(int i=0; i<6; i++) grid.add(new JPanel(){{setBackground(Color.LIGHT_GRAY);setPreferredSize(new Dimension(60, 60));}});
        d.add(grid);
        d.add(Box.createVerticalStrut(30));

        JButton leave = new JButton("Rời nhóm / Xóa chat");
        leave.setForeground(Color.RED);
        leave.putClientProperty(FlatClientProperties.STYLE, "border: 1,1,1,1,red; arc: 10");
        d.add(leave);

        return d;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> { FlatMacLightLaf.setup(); new MainChatDashboard().setVisible(true); });
    }
}
