package client.modals;

import backend.controller.FriendController;
import backend.controller.PostController;
import backend.model.Post;
import backend.model.User;
import backend.repository.UserRepository;
import com.formdev.flatlaf.FlatClientProperties;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

public class UserProfileDialog extends JDialog {
    private final User targetUser;
    private final int currentUserId;
    private final FriendController friendController;
    private final PostController postController;
    private final client.workspace.ClientMainChat mainChat;
    
    private JButton actionBtn;
    private JPanel postFeed;

    public UserProfileDialog(client.workspace.ClientMainChat parent, int targetUserId, int currentUserId) {
        super(parent, "Trang cá nhân", true);
        this.mainChat = parent;
        this.currentUserId = currentUserId;
        this.friendController = new FriendController();
        this.postController = new PostController();
        
        UserRepository userRepo = new UserRepository();
        User user = null;
        try {
            user = userRepo.findById(targetUserId);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        this.targetUser = user;

        if (targetUser == null) {
            JOptionPane.showMessageDialog(parent, "Kh\u00f4ng t\u00ecm th\u1ea5y ng\u01b0\u1eddi d\u00f9ng!");
            dispose();
            return;
        }

        setupUI();
    }

    private void setupUI() {
        setSize(550, 750);
        setLocationRelativeTo(getOwner());
        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);

        // Scrollable Content
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Color.WHITE);
        
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        // 1. Cover & Avatar Area
        JPanel header = createHeader();
        content.add(header);

        // 2. User Info (Name, Bio)
        JPanel info = createInfoSection();
        content.add(info);

        // 3. Stats Area
        JPanel stats = createStatsSection();
        content.add(stats);

        // 4. Action Buttons
        JPanel actions = createActionSection();
        content.add(actions);

        content.add(Box.createVerticalStrut(20));
        
        // 5. User's Posts Label
        JLabel feedTitle = new JLabel("Bài viết của " + targetUser.getUsername());
        feedTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        feedTitle.setBorder(new EmptyBorder(0, 25, 10, 25));
        feedTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(feedTitle);

        // 6. Post Feed
        postFeed = new JPanel();
        postFeed.setLayout(new BoxLayout(postFeed, BoxLayout.Y_AXIS));
        postFeed.setBackground(Color.WHITE);
        postFeed.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(postFeed);

        loadPosts();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(null);
        header.setPreferredSize(new Dimension(550, 240));
        header.setBackground(Color.WHITE);

        // Cover Photo (Gradient fallback)
        JPanel cover = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                String path = targetUser.getCoverUrl();
                boolean imageLoaded = false;
                if (path != null && !path.isEmpty()) {
                    java.io.File imgFile = new java.io.File(path);
                    if (imgFile.exists()) {
                        try {
                            Image img = new ImageIcon(path).getImage();
                            g2.drawImage(img, 0, 0, getWidth(), getHeight(), null);
                            imageLoaded = true;
                        } catch (Exception e) {}
                    }
                }
                
                if (!imageLoaded) {
                    GradientPaint gp = new GradientPaint(0, 0, Color.decode("#6366F1"), getWidth(), getHeight(), Color.decode("#A855F7"));
                    g2.setPaint(gp);
                    g2.fillRect(0, 0, getWidth(), getHeight());
                    
                    // Subtle pattern
                    g2.setColor(new Color(255, 255, 255, 30));
                    for(int i=0; i<getWidth(); i+=40) {
                        for(int j=0; j<getHeight(); j+=40) {
                            g2.fillOval(i, j, 2, 2);
                        }
                    }
                }
                
                // Bottom Fade
                g2.setPaint(new GradientPaint(0, getHeight() - 60, new Color(255, 255, 255, 0), 0, getHeight(), Color.WHITE));
                g2.fillRect(0, getHeight() - 60, getWidth(), 60);

                // Edit Overlay for self
                if (currentUserId == targetUser.getId()) {
                    g2.setColor(new Color(0, 0, 0, 60));
                    g2.fillRoundRect(getWidth() - 160, 20, 140, 32, 12, 12);
                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("Segoe UI Emoji", Font.BOLD, 12));
                    g2.drawString("\ud83d\udcf7 Thay \u0111\u1ed5i \u1ea3nh b\u00eca", getWidth() - 150, 41);
                }
                
                g2.dispose();
            }
        };
        cover.setBounds(0, 0, 550, 180);
        
        if (currentUserId == targetUser.getId()) {
            cover.setCursor(new Cursor(Cursor.HAND_CURSOR));
            cover.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    JFileChooser fc = new JFileChooser();
                    fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("H\u00ecnh \u1ea3nh", "jpg", "png", "jpeg"));
                    if (fc.showOpenDialog(UserProfileDialog.this) == JFileChooser.APPROVE_OPTION) {
                        java.io.File file = fc.getSelectedFile();
                        targetUser.setCoverUrl(file.getAbsolutePath());
                        backend.controller.AuthController authCtrl = new backend.controller.AuthController();
                        if (authCtrl.updateProfile(targetUser)) {
                            backend.util.Logger.info("UserProfile: Cập nhật ảnh bìa cho user ID " + targetUser.getId());
                            JOptionPane.showMessageDialog(UserProfileDialog.this, "Cập nhật ảnh bìa thành công!");
                            cover.repaint();
                        } else {
                            backend.util.Logger.error("UserProfile: Lỗi cập nhật ảnh bìa cho user ID " + targetUser.getId(), null);
                        }
                    }
                }
            });
        }
        
        header.add(cover);

        // Avatar (Circular)
        JLabel avatar = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                // Shadow
                g2.setColor(new Color(0, 0, 0, 30));
                g2.fillOval(2, 2, 116, 116);

                // Border
                g2.setColor(Color.WHITE);
                g2.fillOval(0, 0, 116, 116);
                
                // Content Area
                Shape clip = new java.awt.geom.Ellipse2D.Double(6, 6, 104, 104);
                g2.setClip(clip);
                
                String path = targetUser.getAvatarPath();
                boolean imageLoaded = false;
                if (path != null && !path.isEmpty()) {
                    java.io.File imgFile = new java.io.File(path);
                    if (imgFile.exists()) {
                        try {
                            Image img = new ImageIcon(path).getImage();
                            g2.drawImage(img, 6, 6, 104, 104, null);
                            imageLoaded = true;
                        } catch (Exception e) {}
                    }
                }
                
                if (!imageLoaded) {
                    g2.setPaint(new GradientPaint(0, 0, Color.decode("#F1F5F9"), 116, 116, Color.decode("#CBD5E1")));
                    g2.fillOval(6, 6, 104, 104);
                    g2.setColor(Color.decode("#475569"));
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 40));
                    String initial = targetUser.getUsername().substring(0, 1).toUpperCase();
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(initial, (116 - fm.stringWidth(initial)) / 2, (116 + fm.getAscent() - fm.getDescent()) / 2);
                }
                
                // Edit Overlay for self
                if (currentUserId == targetUser.getId()) {
                    g2.setClip(null);
                    g2.setColor(new Color(0, 0, 0, 100));
                    g2.fillOval(6, 6, 104, 104);
                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 24));
                    g2.drawString("\ud83d\udcf7", 45, 68);
                }
                
                g2.dispose();
            }
        };
        avatar.setBounds(25, 110, 116, 116);
        
        if (currentUserId == targetUser.getId()) {
            avatar.setCursor(new Cursor(Cursor.HAND_CURSOR));
            avatar.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    JFileChooser fc = new JFileChooser();
                    fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("H\u00ecnh \u1ea3nh", "jpg", "png", "jpeg"));
                    if (fc.showOpenDialog(UserProfileDialog.this) == JFileChooser.APPROVE_OPTION) {
                        java.io.File file = fc.getSelectedFile();
                        targetUser.setAvatarPath(file.getAbsolutePath());
                        backend.controller.AuthController authCtrl = new backend.controller.AuthController();
                        if (authCtrl.updateProfile(targetUser)) {
                            backend.util.Logger.info("UserProfile: Cập nhật ảnh đại diện cho user ID " + targetUser.getId());
                            JOptionPane.showMessageDialog(UserProfileDialog.this, "Cập nhật ảnh thành công!");
                            avatar.repaint();
                        } else {
                            backend.util.Logger.error("UserProfile: Lỗi cập nhật ảnh đại diện cho user ID " + targetUser.getId(), null);
                        }
                    }
                }
            });
        }
        
        header.add(avatar);

        return header;
    }

    private JPanel createInfoSection() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(10, 25, 15, 25));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel name = new JLabel(targetUser.getUsername());
        name.setFont(new Font("Segoe UI", Font.BOLD, 28));
        name.setForeground(Color.decode("#1E293B"));
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(name);

        JLabel email = new JLabel(targetUser.getEmail());
        email.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        email.setForeground(Color.decode("#64748B"));
        email.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(email);

        p.add(Box.createVerticalStrut(20));

        // Details cards
        JPanel detailsPanel = new JPanel(new GridLayout(1, 2, 10, 0));
        detailsPanel.setOpaque(false);
        detailsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        detailsPanel.setMaximumSize(new Dimension(500, 70));

        detailsPanel.add(createInfoBlock("📅 Ngày sinh", targetUser.getBirthDate()));
        detailsPanel.add(createInfoBlock("\ud83d\udcde S\u1ed1 \u0111i\u1ec7n tho\u1ea1i", targetUser.getPhoneNumber()));
        
        p.add(detailsPanel);
        p.add(Box.createVerticalStrut(20));

        String bioText = targetUser.getBio();
        if (bioText == null || bioText.isEmpty()) bioText = "Chưa có lời giới thiệu nào.";
        
        JPanel bioBox = new JPanel(new BorderLayout());
        bioBox.setBackground(Color.decode("#F8FAFC"));
        bioBox.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.decode("#F1F5F9"), 1),
            new EmptyBorder(12, 15, 12, 15)
        ));
        bioBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        bioBox.setMaximumSize(new Dimension(500, 100));

        JTextArea bio = new JTextArea(bioText);
        bio.setEditable(false);
        bio.setLineWrap(true);
        bio.setWrapStyleWord(true);
        bio.setOpaque(false);
        bio.setFont(new Font("Segoe UI", Font.ITALIC, 14));
        bio.setForeground(Color.decode("#475569"));
        bioBox.add(bio);
        
        p.add(bioBox);

        if (currentUserId == targetUser.getId()) {
            p.add(Box.createVerticalStrut(20));
            JPanel driveStatus = new JPanel(new BorderLayout());
            driveStatus.setBackground(Color.decode("#F8FAFC"));
            driveStatus.setBorder(new EmptyBorder(10, 15, 10, 15));
            driveStatus.putClientProperty(FlatClientProperties.STYLE, "arc: 12");
            
            boolean linked = backend.util.GoogleDriveService.isAuthorized();
            JLabel driveLbl = new JLabel("☁️ Google Drive: " + (linked ? "Đã liên kết" : "Chưa liên kết"));
            driveLbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
            driveLbl.setForeground(linked ? Color.decode("#10B981") : Color.decode("#64748B"));
            driveStatus.add(driveLbl, BorderLayout.WEST);
            
            p.add(driveStatus);
        }

        return p;
    }

    private JPanel createInfoBlock(String label, String value) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.decode("#F1F5F9"));
        p.setBorder(new EmptyBorder(8, 12, 8, 12));
        p.putClientProperty(FlatClientProperties.STYLE, "arc: 12");

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 11));
        lbl.setForeground(Color.decode("#64748B"));
        
        JLabel val = new JLabel(value != null && !value.isEmpty() ? value : "Chưa cập nhật");
        val.setFont(new Font("Segoe UI", Font.BOLD, 12));
        val.setForeground(Color.decode("#1E293B"));
        
        p.add(lbl, BorderLayout.NORTH);
        p.add(val, BorderLayout.CENTER);
        return p;
    }

    private JPanel createStatsSection() {
        JPanel p = new JPanel(new GridLayout(1, 3, 15, 0));
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(5, 25, 20, 25));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(500, 80));

        int friendCount = friendController.getFriendCount(targetUser.getId());
        int postCount = postController.getPostCount(targetUser.getId());

        p.add(createStatItem("Bạn bè", String.valueOf(friendCount), "#6366F1", "👥"));
        p.add(createStatItem("Bài viết", String.valueOf(postCount), "#10B981", "📝"));
        p.add(createStatItem("Xu", String.valueOf(targetUser.getCoins()), "#F59E0B", "\ud83e\ude99"));

        return p;
    }

    private JPanel createStatItem(String label, String value, String colorHex, String icon) {
        JPanel p = new JPanel(new BorderLayout(5, 2));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.decode("#F1F5F9"), 1),
            new EmptyBorder(10, 10, 10, 10)
        ));
        p.putClientProperty(FlatClientProperties.STYLE, "arc: 15");
        
        JLabel val = new JLabel(icon + " " + value);
        val.setFont(new Font("Segoe UI Emoji", Font.BOLD, 16));
        val.setForeground(Color.decode(colorHex));
        
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lbl.setForeground(Color.decode("#64748B"));
        
        p.add(val, BorderLayout.CENTER);
        p.add(lbl, BorderLayout.SOUTH);
        return p;
    }

    private JPanel createActionSection() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(10, 25, 25, 25));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);

        actionBtn = new JButton();
        actionBtn.setPreferredSize(new Dimension(200, 42));
        actionBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        updateActionButton();
        p.add(actionBtn);

        JButton msgBtn = new JButton("Nhắn tin");
        msgBtn.setPreferredSize(new Dimension(120, 42));
        msgBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12; background: #F1F5F9; borderWidth: 0; focusWidth: 0");
        msgBtn.setForeground(Color.decode("#475569"));
        msgBtn.addActionListener(e -> {
            dispose();
            mainChat.openChatWithUser(targetUser.getId());
        });
        p.add(msgBtn);

        return p;
    }

    private void updateActionButton() {
        String status = friendController.getFriendStatus(currentUserId, targetUser.getId());
        
        if (status.equals("self")) {
            actionBtn.setText("Chỉnh sửa trang cá nhân");
            actionBtn.setBackground(Color.decode("#F1F5F9"));
            actionBtn.setForeground(Color.BLACK);
            actionBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12; borderWidth: 0");
            actionBtn.addActionListener(e -> showEditProfileDialog());
        } else if (status.equals("accepted")) {
            actionBtn.setText("Bạn bè");
            actionBtn.setBackground(Color.decode("#10B981"));
            actionBtn.setForeground(Color.WHITE);
            actionBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12; borderWidth: 0");
        } else if (status.equals("sent")) {
            actionBtn.setText("Đã gửi yêu cầu");
            actionBtn.setEnabled(false);
            actionBtn.setBackground(Color.decode("#E2E8F0"));
            actionBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12; borderWidth: 0");
        } else if (status.equals("received")) {
            actionBtn.setText("Chấp nhận kết bạn");
            actionBtn.setBackground(Color.decode("#6366F1"));
            actionBtn.setForeground(Color.WHITE);
            actionBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12; borderWidth: 0");
            actionBtn.addActionListener(e -> {
                if (friendController.acceptFriendRequest(currentUserId, targetUser.getId())) {
                    updateActionButton();
                    loadPosts();
                    mainChat.openChatWithUser(targetUser.getId());
                    dispose();
                }
            });
        } else {
            actionBtn.setText("Thêm bạn bạn");
            actionBtn.setBackground(Color.decode("#6366F1"));
            actionBtn.setForeground(Color.WHITE);
            actionBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12; borderWidth: 0");
            actionBtn.addActionListener(e -> {
                if (friendController.sendFriendRequest(currentUserId, targetUser.getId())) {
                    updateActionButton();
                }
            });
        }
    }

    private void showEditProfileDialog() {
        JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
        panel.setPreferredSize(new Dimension(400, 350));

        JTextField nameField = new JTextField(targetUser.getUsername());
        JTextArea bioField = new JTextArea(targetUser.getBio());
        bioField.setRows(3);
        bioField.setLineWrap(true);
        
        JTextField dobField = new JTextField(targetUser.getBirthDate() != null ? targetUser.getBirthDate() : "YYYY-MM-DD");
        JTextField phoneField = new JTextField(targetUser.getPhoneNumber() != null ? targetUser.getPhoneNumber() : "");

        panel.add(new JLabel("Tên người dùng:"));
        panel.add(nameField);
        panel.add(new JLabel("Bio:"));
        panel.add(new JScrollPane(bioField));
        panel.add(new JLabel("Ngày sinh (YYYY-MM-DD):"));
        panel.add(dobField);
        panel.add(new JLabel("Số điện thoại:"));
        panel.add(phoneField);

        int result = JOptionPane.showConfirmDialog(this, panel, "Ch\u1ec9nh s\u1eeda th\u00f4ng tin c\u00e1 nh\u00e2n", JOptionPane.OK_CANCEL_OPTION);
        if (result == JOptionPane.OK_OPTION) {
            targetUser.setUsername(nameField.getText());
            targetUser.setBio(bioField.getText());
            targetUser.setBirthDate(dobField.getText());
            targetUser.setPhoneNumber(phoneField.getText());

            backend.controller.AuthController authCtrl = new backend.controller.AuthController();
            if (authCtrl.updateProfile(targetUser)) {
                backend.util.Logger.info("UserProfile: Đã cập nhật thông tin cá nhân cho user ID " + targetUser.getId());
                JOptionPane.showMessageDialog(this, "Cập nhật thành công!");
                getContentPane().removeAll();
                setupUI();
                revalidate();
                repaint();
            } else {
                backend.util.Logger.error("UserProfile: Lỗi cập nhật thông tin cho user ID " + targetUser.getId(), null);
                JOptionPane.showMessageDialog(this, "Lỗi cập nhật!");
            }
        }
    }

    private void loadPosts() {
        backend.util.Logger.info("UserProfile: Đang tải bài viết cho user ID " + targetUser.getId());
        postFeed.removeAll();
        List<Post> posts = postController.getUserPosts(targetUser.getId(), currentUserId);
        
        if (posts.isEmpty()) {
            JPanel empty = new JPanel();
            empty.setLayout(new BoxLayout(empty, BoxLayout.Y_AXIS));
            empty.setBackground(Color.WHITE);
            empty.setBorder(new EmptyBorder(40, 25, 40, 25));
            empty.setAlignmentX(Component.CENTER_ALIGNMENT);
            
            JLabel icon = new JLabel("\ud83d\udcf4");
            icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 48));
            icon.setAlignmentX(Component.CENTER_ALIGNMENT);
            
            JLabel text = new JLabel("Không có bài viết nào để hiển thị.");
            text.setFont(new Font("Segoe UI", Font.BOLD, 14));
            text.setForeground(Color.decode("#94A3B8"));
            text.setAlignmentX(Component.CENTER_ALIGNMENT);
            
            empty.add(icon);
            empty.add(Box.createVerticalStrut(10));
            empty.add(text);
            postFeed.add(empty);
        } else {
            for (Post post : posts) {
                postFeed.add(createPostItem(post));
                postFeed.add(Box.createVerticalStrut(20));
            }
        }
        postFeed.revalidate();
        postFeed.repaint();
    }

    private JPanel createPostItem(Post post) {
        JPanel p = new JPanel(new BorderLayout(15, 12));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.decode("#F1F5F9"), 1),
            new EmptyBorder(15, 20, 15, 20)
        ));
        p.putClientProperty(FlatClientProperties.STYLE, "arc: 16");
        p.setMaximumSize(new Dimension(500, 500));

        // Content
        JTextArea content = new JTextArea(post.getContent());
        content.setEditable(false);
        content.setLineWrap(true);
        content.setWrapStyleWord(true);
        content.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        content.setForeground(Color.decode("#1E293B"));
        p.add(content, BorderLayout.CENTER);

        // Footer
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        
        String timeStr = new java.text.SimpleDateFormat("HH:mm, dd/MM/yyyy").format(post.getCreatedAt());
        JLabel time = new JLabel("\ud83d\udd52 " + timeStr);
        time.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 11));
        time.setForeground(Color.decode("#94A3B8"));
        
        JLabel type = new JLabel(post.getType().toUpperCase());
        type.setFont(new Font("Segoe UI", Font.BOLD, 10));
        type.setForeground(Color.decode("#6366F1"));
        
        footer.add(time, BorderLayout.WEST);
        footer.add(type, BorderLayout.EAST);
        p.add(footer, BorderLayout.SOUTH);

        return p;
    }
}
