package client.workspace;

import backend.model.Notification;
import com.formdev.flatlaf.FlatClientProperties;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

public class NotificationPanel extends JPanel {
    private final int userId;
    private final JPanel listPanel;
    private final JScrollPane scrollPane;
    private final backend.controller.NotificationController controller;
    private java.util.function.Consumer<Integer> unreadCountCallback;

    public NotificationPanel(int userId, java.util.function.Consumer<Integer> unreadCountCallback) {
        this.userId = userId;
        this.unreadCountCallback = unreadCountCallback;
        this.controller = new backend.controller.NotificationController();
        
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(new EmptyBorder(20, 30, 20, 30));
        
        JLabel title = new JLabel("Thông báo");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        header.add(title, BorderLayout.WEST);

        JButton markReadBtn = new JButton("Đánh dấu đã đọc hết");
        markReadBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12; background: #F1F5F9; borderWidth: 0");
        markReadBtn.addActionListener(e -> {
            backend.util.Logger.info("Notification: Người dùng đánh dấu tất cả đã đọc.");
            controller.markAllAsRead(userId);
            refresh();
        });
        header.add(markReadBtn, BorderLayout.EAST);
        
        add(header, BorderLayout.NORTH);

        // List
        listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(Color.WHITE);
        
        scrollPane = new JScrollPane(listPanel);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);
    }

    public void refresh() {
        backend.util.Logger.info("Notification: Đang làm mới danh sách thông báo...");
        listPanel.removeAll();
        List<Notification> notifications = controller.getNotifications(userId);
        
        if (notifications.isEmpty()) {
            JLabel empty = new JLabel("Không có thông báo nào.");
            empty.setBorder(new EmptyBorder(40, 0, 0, 0));
            empty.setAlignmentX(Component.CENTER_ALIGNMENT);
            empty.setForeground(Color.GRAY);
            listPanel.add(empty);
        } else {
            for (Notification n : notifications) {
                listPanel.add(createNotificationItem(n));
                listPanel.add(Box.createVerticalStrut(1));
            }
        }
        
        listPanel.revalidate();
        listPanel.repaint();
        
        if (unreadCountCallback != null) {
            new Thread(() -> {
                int unread = controller.getUnreadCount(userId);
                SwingUtilities.invokeLater(() -> unreadCountCallback.accept(unread));
            }).start();
        }
    }

    private JPanel createNotificationItem(Notification n) {
        JPanel p = new JPanel(new BorderLayout(15, 0));
        p.setBackground(n.isRead() ? Color.WHITE : Color.decode("#F0F9FF")); // Light blue for unread
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, Color.decode("#F1F5F9")),
            new EmptyBorder(15, 30, 15, 30)
        ));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));

        // Icon based on type
        String icon = "\ud83d\udd14"; // 🔔
        if ("LIKE".equals(n.getType())) icon = "\u2764\ufe0f"; // ❤️
        else if ("COMMENT".equals(n.getType())) icon = "\ud83d\udcac"; // 💬
        else if ("MESSAGE".equals(n.getType())) icon = "\ud83d\udce7"; // 📧
        else if ("SYSTEM".equals(n.getType())) icon = "\ud83d\udee1\ufe0f"; // 🛡️
        else if ("ADMIN".equals(n.getType())) icon = "\u2b50"; // ⭐
        else if ("TAG".equals(n.getType())) icon = "\ud83c\udff7\ufe0f"; // 🏷️

        JLabel iconLbl = new JLabel(icon);
        iconLbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 24));
        p.add(iconLbl, BorderLayout.WEST);

        // Content
        JPanel textPanel = new JPanel(new GridLayout(2, 1, 0, 2));
        textPanel.setOpaque(false);
        
        JLabel content = new JLabel("<html>" + n.getContent() + "</html>");
        content.setFont(new Font("Segoe UI", n.isRead() ? Font.PLAIN : Font.BOLD, 14));
        textPanel.add(content);

        JLabel time = new JLabel(n.getCreatedAt().toString());
        time.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        time.setForeground(Color.GRAY);
        textPanel.add(time);

        p.add(textPanel, BorderLayout.CENTER);

        return p;
    }
}
