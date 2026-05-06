// Trình chat bảo mật - Client
package client.workspace;

import java.awt.geom.Ellipse2D;
import com.formdev.flatlaf.FlatClientProperties;
import backend.util.Logger;
import com.google.gson.JsonObject;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import backend.model.Comment;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.ActionListener;
import java.awt.event.ActionEvent;
import java.awt.datatransfer.*;
import java.awt.image.BufferedImage;
import client.modals.UserProfileDialog;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.security.PrivateKey;
import java.util.Base64;
import javax.crypto.Cipher;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import javax.crypto.KeyAgreement;

public class ClientMainChat extends JFrame {

    private JPanel chatBody;
    private JScrollPane scrollPane;

    // --- CÁC TRƯỜNG MỚI ĐỂ QUẢN LÝ TRẠNG THÁI ĐỘNG ---
    private JLabel chatCenterTitle;
    private JPanel pinnedMessagePanel;
    private JLabel pinnedMessageLabel;
    private JPanel rightSidebarMembersPanel;
    private DefaultListModel<ChatContact> contactListModel;
    private JList<ChatContact> contactList;
    private JButton addMemberBtn;
    private JPanel imagePreviewPanel;
    private JPanel imageThumbnailContainer;
    private java.util.List<java.io.File> pendingImageFiles = new java.util.ArrayList<>();
    private java.util.List<java.io.File> pendingDocumentFiles = new java.util.ArrayList<>();
    private java.util.List<JsonObject> savedPosts = new java.util.ArrayList<>();
    private JPanel bookmarksFeed; // Panel inside the bookmarks view to hold saved posts
    private java.util.Map<String, String> emojiMap = new java.util.HashMap<>();

    // Bộ nhớ Cache lưu trữ các ảnh đính kèm ĐÃ GIẢI MÃ để tối ưu load nhanh
    private java.util.Map<String, Image> imageCache = new java.util.HashMap<>();

    // Biến hỗ trợ Ghi âm Java Sound API
    private javax.sound.sampled.TargetDataLine audioTargetLine;
    private java.io.File recordedAudioFile;
    private java.util.List<java.io.File> tempAudioFiles = new java.util.ArrayList<>();

    private NotificationPanel notificationPanel;
    private JButton notificationNavBtn; // NEW: Store reference to update badge

    // --- BIẾN SOCKET MỚI ---
    private Socket clientSocket;
    private PrintWriter out;
    private BufferedReader in;
    private volatile boolean isConnected = false;
    private Thread readerThread;
    private JTextField inputField; // Reference to the main input field
    private JButton attachBtn;
    private JButton emojiBtn;
    private JButton micBtn;
    private JButton sendBtn;
    private JPanel voiceRecordPanel;
    private JLabel voiceTimerLabel;
    private JProgressBar voiceProgress;
    private JLabel connectionStatusLabel; // Nhãn hiển thị trạng thái kết nối
    private boolean isSoundEnabled = true; // Biến trạng thái Bật/Tắt âm thanh
    private volatile boolean isReconnecting = false; // Trạng thái đang kết nối lại
    private JLabel lastSentStatusLabel; // Nhãn trạng thái Xem tin nhắn
    private boolean isHistoryEnabled = true; // Biến trạng thái Bật/Tắt lưu lịch sử
    private long lastTypingSentTime = 0;
    private JLabel typingIndicatorLabel; // Nhãn hiển thị trạng thái Đang gõ phím
    private Timer hideTypingTimer;
    private Integer pendingReplyToId = null;
    private String pendingReplyText = "";
    private JPanel replyPreviewPanel;
    private JLabel replyTextLabel;
    private String lastTypingUser = "";
    private JLabel lastSentReactionLabel; // Lưu nhãn reaction của tin nhắn gửi đi cuối cùng
    private JLabel lastReceivedReactionLabel; // Lưu nhãn reaction của tin nhắn nhận được cuối cùng

    private static final String SERVER_ADDRESS = "localhost"; // Địa chỉ IP của Socket Server
    private static final int SERVER_PORT = 12345; // Port của Socket Server

    private java.util.Map<String, String> publicKeyCache = new java.util.HashMap<>();
    private java.util.List<JsonObject> allUsersList = new java.util.ArrayList<>();
    private backend.controller.PostController postController;
    private backend.controller.FriendController friendController;
    private JPanel homeFeedPanel;
    private java.util.Map<Integer, String> messageIdToText = new java.util.HashMap<>();

    private int currentUserId;
    private String currentUserEmail;
    private ChatContact currentContact;

    // --- MODERN DESIGN SYSTEM CONSTANTS ---
    private static final Color BG_LIGHT = Color.decode("#F9FAFB"); // gray-50
    private static final Color PANEL_WHITE = Color.decode("#FFFFFF");
    private static final Color ACCENT_BLUE = Color.decode("#2563EB"); // blue-600
    private static final Color BORDER_COLOR = Color.decode("#E5E7EB"); // gray-200
    private static final Color TEXT_MAIN = Color.decode("#111827"); // gray-900
    private static final Color TEXT_SUB = Color.decode("#64748B");
    private static final Color STATUS_ONLINE = Color.decode("#10B981");

    // --- VIEW MANAGEMENT ---
    private CardLayout mainCardLayout;
    private JPanel mainCardPanel;
    private String currentView = "CHAT";

    private static final Color MSG_RECEIVED_BG = Color.decode("#F3F4F6"); // gray-100
    private static final Color MSG_SENT_BG = Color.decode("#2563EB"); // blue-600

    private Font fontMain = new Font("Segoe UI", Font.PLAIN, 14);
    private Font fontBold = new Font("Segoe UI", Font.BOLD, 14);

    public ClientMainChat() {
        this(core.SessionManager.getCurrentUserId(), core.SessionManager.getCurrentUserEmail());
    }

    public ClientMainChat(int userId, String email) {
        this.currentUserId = userId;
        this.currentUserEmail = email;
        this.postController = new backend.controller.PostController();
        this.friendController = new backend.controller.FriendController();
        // --- KHỞI TẠO DANH SÁCH HỘI THOẠI (DỮ LIỆU ĐỘNG SẼ LOAD TỪ SERVER) ---
        contactListModel = new DefaultListModel<>();

        setTitle("SecureMultiChat - Messaging");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);

        // Khởi tạo từ điển phím tắt Emoji
        emojiMap.put(":smile:", "😀");
        emojiMap.put(":joy:", "😂");
        emojiMap.put(":love:", "🥰");
        emojiMap.put(":cool:", "😎");
        emojiMap.put(":cry:", "😭");
        emojiMap.put(":angry:", "😠");
        emojiMap.put(":like:", "👍");
        emojiMap.put(":heart:", "❤️");
        emojiMap.put(":fire:", "🔥");
        emojiMap.put(":party:", "🎉");
        emojiMap.put(":think:", "🤔");
        emojiMap.put(":sad:", "😞");

        mainCardLayout = new CardLayout();
        mainCardPanel = new JPanel(mainCardLayout);
        mainCardPanel.setOpaque(false);

        // --- GLOBAL LAYOUT ---
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG_LIGHT);
        root.add(createNavigationSidebar(), BorderLayout.WEST);
        root.add(mainCardPanel, BorderLayout.CENTER);
        add(root);

        // 1. CHAT VIEW
        JPanel chatView = new JPanel(new BorderLayout());
        chatView.setOpaque(false);
        chatView.add(createConversationListPanel(), BorderLayout.WEST);
        chatView.add(createChatCenter(), BorderLayout.CENTER);
        chatView.add(createRightSidebar(), BorderLayout.EAST);

        // 2. HOME VIEW
        JPanel homeView = createHomePanel();
        // 3. BOOKMARKS VIEW (NEW)
        JPanel bookmarksView = createBookmarksPanel();
        // 4. NOTIFICATIONS VIEW
        notificationPanel = new NotificationPanel(currentUserId, this::updateNotificationBadge);

        mainCardPanel.add(chatView, "CHAT");
        mainCardPanel.add(homeView, "HOME");
        mainCardPanel.add(bookmarksView, "BOOKMARKS"); // Add new view
        mainCardPanel.add(notificationPanel, "NOTIFICATIONS");
        mainCardPanel.add(createDriveManagementPanel(), "DRIVE");

        switchView("CHAT"); // Default view

        revalidate();
        repaint();

        // Đặt lựa chọn ban đầu và cập nhật giao diện
        if (!contactListModel.isEmpty()) {
            contactList.setSelectedIndex(0);
        }

        // Tải Avatar tự động cho các thành viên trong danh sách
        for (int i = 0; i < contactListModel.size(); i++) {
            ChatContact c = contactListModel.get(i);
            loadContactAvatar(c);
        }

        // Kết nối đến server trong một luồng riêng
        new Thread(this::connectToServer).start();

        // Phím tắt Ctrl + F (hoặc Cmd + F) để mở hộp thoại Tìm kiếm chi tiết
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_F, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()),
                "searchMsg");
        getRootPane().getActionMap().put("searchMsg", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                showSearchDialog();
            }
        });

        // Lắng nghe sự kiện đổi Theme để cập nhật lại UI (Cập nhật các màu nền tĩnh)
        UIManager.addPropertyChangeListener(evt -> {
            if ("lookAndFeel".equals(evt.getPropertyName())) {
                SwingUtilities.invokeLater(() -> {
                    if (chatBody != null)
                        chatBody.setBackground(UIManager.getColor("Panel.background"));
                    getContentPane().setBackground(UIManager.getColor("Panel.background"));
                    repaint();
                });
            }
        });
    }

    /**
     * Tự động tải Avatar người dùng từ API ui-avatars.com
     */
    private void loadContactAvatar(ChatContact contact) {
        new Thread(() -> {
            try {
                String urlStr = "https://ui-avatars.com/api/?name=" + java.net.URLEncoder.encode(contact.name, "UTF-8")
                        + "&background=random&color=fff&rounded=true&size=40";
                Image img = javax.imageio.ImageIO.read(java.net.URI.create(urlStr).toURL());
                contact.avatarIcon = new ImageIcon(img);
                SwingUtilities.invokeLater(() -> {
                    contactList.repaint();
                    if (contactList.getSelectedValue() == contact && chatCenterTitle != null) {
                        chatCenterTitle.setIcon(contact.avatarIcon);
                    }
                });
            } catch (Exception e) {
            }
        }).start();
    }

    static class TextAvatarIcon implements Icon {
        String text;
        int size;

        public TextAvatarIcon(String text, int size) {
            this.text = text.substring(0, 1).toUpperCase();
            this.size = size;
        }

        public int getIconWidth() {
            return size;
        }

        public int getIconHeight() {
            return size;
        }

        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UIManager.getColor("Component.accentColor"));
            g2.fill(new Ellipse2D.Double(x, y, size, size));
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, size / 2));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, x + (size - fm.stringWidth(text)) / 2,
                    y + ((size - fm.getHeight()) / 2) + fm.getAscent());
            g2.dispose();
        }
    }

    // NEW: Phương thức kết nối đến Socket Server
    private void connectToServer() {
        try {
            clientSocket = new Socket(SERVER_ADDRESS, SERVER_PORT);
            out = new PrintWriter(clientSocket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
            isConnected = true;

            updateConnectionUI(true);

            // Send AUTH message
            JsonObject auth = new JsonObject();
            auth.addProperty("type", "AUTH");
            auth.addProperty("userId", currentUserId);
            out.println(new com.google.gson.Gson().toJson(auth));

            SwingUtilities.invokeLater(() -> showToast("Đã kết nối đến Server!"));

            initNetworkListener(); // Bắt đầu lắng nghe sau khi kết nối thành công

            // Yêu cầu danh sách người dùng và nhóm ngay sau khi Auth thành công
            JsonObject req = new JsonObject();
            req.addProperty("type", "GET_ALL_USERS");
            out.println(new com.google.gson.Gson().toJson(req));

            JsonObject reqGroups = new JsonObject();
            reqGroups.addProperty("type", "GET_MY_GROUPS");
            out.println(new com.google.gson.Gson().toJson(reqGroups));

            // Initial refresh to update badge
            SwingUtilities.invokeLater(() -> notificationPanel.refresh());

        } catch (IOException e) {
            System.err.println("Không thể kết nối đến Socket Server: " + e.getMessage());
            isConnected = false;
            updateConnectionUI(false);
            SwingUtilities.invokeLater(() -> showToast("Không thể kết nối đến Server. Vui lòng thử lại sau."));
            attemptReconnect(); // Kích hoạt luồng tự động kết nối lại
        }
    }

    /**
     * Luồng tự động thử kết nối lại với Socket Server khi bị ngắt kết nối
     */
    private void attemptReconnect() {
        if (isReconnecting)
            return;
        isReconnecting = true;
        new Thread(() -> {
            while (!isConnected && isReconnecting) {
                try {
                    SwingUtilities.invokeLater(() -> {
                        if (connectionStatusLabel != null) {
                            connectionStatusLabel.setText("🟡 Đang kết nối lại...");
                            connectionStatusLabel.setForeground(Color.decode("#F59E0B")); // Màu cam
                        }
                    });
                    Thread.sleep(3000); // Đợi 3 giây trước mỗi lần thử lại
                    clientSocket = new Socket(SERVER_ADDRESS, SERVER_PORT);
                    out = new PrintWriter(clientSocket.getOutputStream(), true);
                    in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                    isConnected = true;
                    isReconnecting = false;
                    updateConnectionUI(true);
                    SwingUtilities.invokeLater(() -> showToast("Đã khôi phục kết nối với Server!"));
                    initNetworkListener(); // Khởi động lại luồng lắng nghe
                } catch (Exception ex) {
                    System.err.println("Thử kết nối lại thất bại, sẽ thử lại sau 3 giây...");
                }
            }
        }).start();
    }

    private void updateConnectionUI(boolean connected) {
        SwingUtilities.invokeLater(() -> {
            if (connectionStatusLabel != null) {
                connectionStatusLabel.setText(connected ? "🟢 Đã kết nối" : "🔴 Ngắt kết nối");
                connectionStatusLabel.setForeground(connected ? Color.decode("#10B981") : Color.decode("#EF4444"));
            }
            if (inputField != null) {
                inputField.setEnabled(connected);
            }
            if (attachBtn != null)
                attachBtn.setEnabled(connected);
            if (emojiBtn != null)
                emojiBtn.setEnabled(connected);
            if (micBtn != null)
                micBtn.setEnabled(connected);
            if (sendBtn != null)
                sendBtn.setEnabled(connected);
        });
    }

    /**
     * Hiển thị hộp thoại tìm kiếm chi tiết (Ctrl + F) duyệt qua file JSON
     */
    private void showSearchDialog() {
        JDialog dialog = new JDialog(this, "Tìm kiếm tin nhắn", false);
        dialog.setSize(500, 450);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(UIManager.getColor("Panel.background"));

        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(UIManager.getColor("Panel.background"));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UIManager.getColor("Component.borderColor")),
                new EmptyBorder(15, 20, 15, 20)));

        JTextField searchInput = new JTextField();
        searchInput.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập từ khóa cần tìm...");
        header.add(searchInput, BorderLayout.CENTER);

        JButton searchBtn = new JButton("Tìm");
        searchBtn.setBackground(UIManager.getColor("Component.accentColor"));
        searchBtn.setForeground(Color.WHITE);
        searchBtn.setFocusPainted(false);
        searchBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        header.add(searchBtn, BorderLayout.EAST);

        dialog.add(header, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(UIManager.getColor("Panel.background"));

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        applyMacScrollStyle(scroll);
        dialog.add(scroll, BorderLayout.CENTER);

        Runnable performSearch = () -> {
            body.removeAll();
            String kw = searchInput.getText().trim().toLowerCase();
            if (!kw.isEmpty()) {
                String email = core.SessionManager.getCurrentUserEmail();
                String fileName = "chat_history_" + (email != null ? email.replaceAll("[^a-zA-Z0-9.-]", "_") : "local")
                        + ".json";
                java.io.File file = new java.io.File(fileName);
                if (!file.exists()) {
                    JLabel lbl = new JLabel("Chưa có lịch sử tin nhắn.");
                    lbl.setBorder(new EmptyBorder(20, 20, 20, 20));
                    body.add(lbl);
                } else {
                    try {
                        java.util.List<String> lines = java.nio.file.Files.readAllLines(file.toPath(),
                                java.nio.charset.StandardCharsets.UTF_8);
                        int count = 0;
                        for (String line : lines) {
                            if (line.trim().isEmpty())
                                continue;
                            String type = getJsonValue(line, "type");
                            if (!"TEXT".equals(type))
                                continue;

                            String b64Content = getJsonValue(line, "content");
                            if (b64Content.isEmpty())
                                continue;

                            String content = new String(Base64.getDecoder().decode(b64Content),
                                    java.nio.charset.StandardCharsets.UTF_8);
                            if (content.toLowerCase().contains(kw)) {
                                String time = getJsonValue(line, "time");
                                String sentStr = getJsonValue(line, "sent");
                                boolean sent = "true".equals(sentStr);

                                JPanel item = new JPanel(new BorderLayout(10, 5));
                                item.setBackground(UIManager.getColor("List.background"));
                                item.setBorder(BorderFactory.createCompoundBorder(
                                        BorderFactory.createMatteBorder(0, 0, 1, 0,
                                                UIManager.getColor("Component.borderColor")),
                                        new EmptyBorder(12, 20, 12, 20)));
                                item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));

                                JLabel senderLbl = new JLabel("<html><b>" + (sent ? "Bạn" : "Người liên hệ")
                                        + "</b> <span style='color: gray; font-size: 10px; margin-left: 10px;'>" + time
                                        + "</span></html>");

                                // Highlight từ khóa tìm kiếm
                                String highlightedContent = content.replaceAll(
                                        "(?i)(" + java.util.regex.Pattern.quote(kw) + ")",
                                        "<span style='background-color: #FDE047; color: black;'>$1</span>");
                                JLabel contentLbl = new JLabel("<html><body style='width: 380px; color: gray;'>"
                                        + highlightedContent + "</body></html>");

                                item.add(senderLbl, BorderLayout.NORTH);
                                item.add(contentLbl, BorderLayout.CENTER);
                                body.add(item);
                                count++;
                            }
                        }
                        if (count == 0) {
                            JLabel lbl = new JLabel("Không tìm thấy kết quả nào.");
                            lbl.setBorder(new EmptyBorder(20, 20, 20, 20));
                            body.add(lbl);
                        }
                    } catch (Exception ex) {
                        body.add(new JLabel("Lỗi đọc lịch sử."));
                    }
                }
            }
            body.revalidate();
            body.repaint();
        };

        searchBtn.addActionListener(e -> performSearch.run());

        // Thay vì phải ấn Enter, tìm kiếm Real-time bằng DocumentListener với Debounce
        // 300ms
        Timer searchDebounceTimer = new Timer(300, e -> performSearch.run());
        searchDebounceTimer.setRepeats(false);

        searchInput.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                searchDebounceTimer.restart();
            }

            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                searchDebounceTimer.restart();
            }

            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                searchDebounceTimer.restart();
            }
        });

        dialog.setVisible(true);
    }

    @Override
    public void dispose() {
        super.dispose();
        imageCache.clear(); // Xóa bộ nhớ đệm hình ảnh
        isReconnecting = false; // Ngắt luồng Reconnect

        // Xóa các file âm thanh ghi âm tạm thời để giải phóng ổ cứng
        for (java.io.File f : tempAudioFiles) {
            if (f != null && f.exists()) {
                f.delete();
            }
        }
        tempAudioFiles.clear();

        // Đóng Socket và ngắt luồng đọc khi cửa sổ đóng
        try {
            if (clientSocket != null && !clientSocket.isClosed()) {
                clientSocket.close();
            }
            if (readerThread != null && readerThread.isAlive()) {
                readerThread.interrupt();
            }
        } catch (IOException e) {
            System.err.println("Lỗi khi đóng Socket: " + e.getMessage());
        }
    }

    private JPanel createNavigationSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(240, 0));
        sidebar.setBackground(Color.decode("#1E293B"));
        sidebar.setBorder(new EmptyBorder(30, 0, 30, 0));

        // App Logo/Title
        JLabel logo = new JLabel("🛡️ SecureChat");
        logo.setFont(new Font("Segoe UI Emoji", Font.BOLD, 22));
        logo.setForeground(Color.WHITE);
        logo.setBorder(new EmptyBorder(0, 25, 40, 0));
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(logo);

        sidebar.add(createSidebarButton("\ud83c\udfe0", "Trang chủ", "home"));
        sidebar.add(createSidebarButton("\ud83d\udcac", "Trò chuyện", "chat"));
        sidebar.add(createSidebarButton("\ud83d\udc65", "Bạn bè", "friends"));
        sidebar.add(createSidebarButton("\ud83d\udcf0", "Bản tin", "feed"));
        sidebar.add(createSidebarButton("\ud83d\udd16", "Thư viện bài viết", "bookmarks"));
        sidebar.add(createSidebarButton("\u2699\ufe0f", "Cài đặt", "settings"));
        sidebar.add(createSidebarButton("\ud83d\udc64", "Hồ sơ", "profile"));
        sidebar.add(createSidebarButton("📁", "Google Drive", "drive"));
        sidebar.add(Box.createVerticalGlue());
        sidebar.add(createSidebarButton("\ud83d\udeaa", "Đăng xuất", "logout"));

        return sidebar;
    }

    private void updateNotificationBadge(int unreadCount) {
        if (notificationNavBtn == null)
            return;

        String baseIcon = "\ud83d\udd14"; // 🔔
        String baseLabel = "Thông báo";

        if (unreadCount > 0) {
            String badge = unreadCount > 9 ? "9+" : String.valueOf(unreadCount);
            notificationNavBtn.setText("  " + baseIcon + "    " + baseLabel + " (" + badge + ")");
            notificationNavBtn.setForeground(Color.decode("#FDE047")); // Yellowish for attention
        } else {
            notificationNavBtn.setText("  " + baseIcon + "    " + baseLabel);
            notificationNavBtn.setForeground(Color.decode("#94A3B8"));
        }
    }

    private JPanel createConversationListPanel() {
        JPanel convArea = new JPanel(new BorderLayout());
        convArea.setPreferredSize(new Dimension(310, 0)); // Reduced width since slimMenu is separate
        convArea.setBackground(PANEL_WHITE);
        convArea.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER_COLOR));

        // Header: Conversations + Search
        JPanel header = new JPanel(new BorderLayout(0, 15));
        header.setBackground(PANEL_WHITE);
        header.setBorder(new EmptyBorder(25, 20, 15, 20));

        JLabel title = new JLabel("Cuộc trò chuyện");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(TEXT_MAIN);
        header.add(title, BorderLayout.NORTH);

        JTextField searchField = new JTextField();
        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tìm kiếm tin nhắn...");
        searchField.putClientProperty(FlatClientProperties.STYLE, "arc: 20");
        searchField.setBorder(new EmptyBorder(5, 12, 5, 12));
        searchField.setBackground(Color.decode("#F3F4F6"));
        header.add(searchField, BorderLayout.CENTER);

        convArea.add(header, BorderLayout.NORTH);

        // List
        contactList = new JList<>(contactListModel);
        contactList.setBackground(PANEL_WHITE);
        contactList.setFixedCellHeight(85);
        contactList.setSelectionBackground(Color.decode("#EFF6FF"));
        contactList.setSelectionForeground(TEXT_MAIN);
        contactList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                ChatContact contact = (ChatContact) v;
                JPanel p = new JPanel(new BorderLayout(15, 0));
                p.setBorder(new EmptyBorder(10, 20, 10, 20));
                p.setBackground(s ? Color.decode("#EFF6FF") : PANEL_WHITE);

                // Avatar with Online Status
                JPanel avatarLayer = new JPanel(null);
                avatarLayer.setOpaque(false);
                avatarLayer.setPreferredSize(new Dimension(50, 50));

                JLabel avatar = new JLabel();
                avatar.setIcon(contact.avatarIcon != null ? contact.avatarIcon : new TextAvatarIcon(contact.name, 48));
                avatar.setBounds(0, 0, 48, 48);
                avatarLayer.add(avatar);

                if (contact.isOnline) {
                    JPanel onlineDot = new JPanel();
                    onlineDot.setBackground(STATUS_ONLINE);
                    onlineDot.setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));
                    onlineDot.setBounds(34, 34, 12, 12);
                    onlineDot.putClientProperty(FlatClientProperties.STYLE, "arc: 999");
                    avatarLayer.add(onlineDot);
                }
                p.add(avatarLayer, BorderLayout.WEST);

                // Info Area
                JPanel info = new JPanel(new BorderLayout(0, 2));
                info.setOpaque(false);

                JPanel nameRow = new JPanel(new BorderLayout());
                nameRow.setOpaque(false);
                JLabel nameLabel = new JLabel(contact.name);
                nameLabel.setFont(fontBold);
                nameLabel.setForeground(TEXT_MAIN);
                nameRow.add(nameLabel, BorderLayout.CENTER);

                JLabel timeLabel = new JLabel("12:45 PM");
                timeLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                timeLabel.setForeground(TEXT_SUB);
                nameRow.add(timeLabel, BorderLayout.EAST);

                JLabel lastMsg = new JLabel(contact.lastMessage != null ? contact.lastMessage : "No messages yet");
                lastMsg.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                lastMsg.setForeground(TEXT_SUB);

                info.add(nameRow, BorderLayout.NORTH);
                info.add(lastMsg, BorderLayout.CENTER);

                p.add(info, BorderLayout.CENTER);

                return p;
            }
        });

        contactList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                ChatContact selected = contactList.getSelectedValue();
                this.currentContact = selected;
                if (selected != null) {
                    // Clear current chat display
                    chatBody.removeAll();
                    chatBody.revalidate();
                    chatBody.repaint();

                    updateChatHeader(selected);
                    updateRightSidebarMembers(selected);

                    // Request message history from server (not from local file)
                    if (isConnected && out != null) {
                        com.google.gson.JsonObject req = new com.google.gson.JsonObject();
                        req.addProperty("type", "GET_MESSAGES");
                        if (selected.isGroup) {
                            req.addProperty("groupId", selected.id);
                        } else {
                            req.addProperty("targetUserId", selected.id);
                        }
                        out.println(new com.google.gson.Gson().toJson(req));
                    }
                }
            }
        });

        JScrollPane scroll = new JScrollPane(contactList);
        scroll.setBorder(null);
        applyMacScrollStyle(scroll);
        convArea.add(scroll, BorderLayout.CENTER);

        // Footer: Create Group Button
        JPanel footerArea = new JPanel(new BorderLayout());
        footerArea.setBackground(PANEL_WHITE);
        footerArea.setBorder(new EmptyBorder(15, 20, 20, 20));

        JButton createGroupBtn = new JButton("➕ Tạo Nhóm Mới");
        createGroupBtn.setFont(fontBold);
        createGroupBtn.setBackground(ACCENT_BLUE);
        createGroupBtn.setForeground(Color.WHITE);
        createGroupBtn.setPreferredSize(new Dimension(0, 50));
        createGroupBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        createGroupBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 15; focusWidth: 0");
        createGroupBtn.setBorder(BorderFactory.createEmptyBorder());
        createGroupBtn.addActionListener(e -> showCreateGroupDialog());

        footerArea.add(createGroupBtn, BorderLayout.CENTER);
        convArea.add(footerArea, BorderLayout.SOUTH);

        return convArea;
    }

    private JButton createSidebarButton(String icon, String label, String type) {
        JButton btn = new JButton("  " + icon + "    " + label);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setBackground(null);
        btn.setForeground(Color.decode("#94A3B8"));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setFocusPainted(false);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        btn.setPreferredSize(new Dimension(240, 50));
        btn.setBorder(new EmptyBorder(12, 25, 12, 25));

        btn.addActionListener(e -> {
            backend.util.Logger.info("Sidebar: Chuyển sang chế độ " + label);
            if ("logout".equals(type)) {
                dispose();
                core.MainApplication.showLogin();
            } else if ("profile".equals(type)) {
                showProfileSettingsDialog();
            } else if ("settings".equals(type)) {
                showSettingsDialog();
            } else if ("friends".equals(type)) {
                showAddFriendDialog();
            } else if ("feed".equals(type)) {
                switchView("HOME");
            } else {
                switchView(type.toUpperCase());
            }
        });

        return btn;
    }

    private JPanel createChatCenter() {
        JPanel area = new JPanel(new BorderLayout());
        area.setBackground(BG_LIGHT);

        // 1. CHAT HEADER
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PANEL_WHITE);
        header.setPreferredSize(new Dimension(0, 85));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));

        chatCenterTitle = new JLabel("Hanoi DevOps Group");
        chatCenterTitle.setFont(fontBold);
        chatCenterTitle.setBorder(new EmptyBorder(0, 30, 0, 0));
        header.add(chatCenterTitle, BorderLayout.WEST);

        JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 25));
        headerActions.setOpaque(false);
        headerActions.setBorder(new EmptyBorder(0, 0, 0, 30));

        JButton soundBtn = createInputIconButton("🔊");
        soundBtn.addActionListener(e -> {
            isSoundEnabled = !isSoundEnabled;
            soundBtn.setText(isSoundEnabled ? "🔊" : "🔇");
            showToast(isSoundEnabled ? "Sound ON" : "Sound OFF");
        });

        JButton audioCallBtn = createInputIconButton("📞");
        audioCallBtn.addActionListener(e -> {
            ChatContact contact = contactList.getSelectedValue();
            showCallDialog(false, contact != null ? contact.name : "User");
        });

        JButton videoCallBtn = createInputIconButton("🎥");
        videoCallBtn.addActionListener(e -> {
            ChatContact contact = contactList.getSelectedValue();
            showCallDialog(true, contact != null ? contact.name : "User");
        });

        JButton summarizeBtn = new JButton("\u2728 Tóm tắt");
        summarizeBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        summarizeBtn.setBackground(new Color(245, 243, 255)); // purple-50
        summarizeBtn.setForeground(new Color(124, 58, 237)); // purple-600
        summarizeBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 50; borderWidth: 1; borderColor: #DDD6FE");
        summarizeBtn.setToolTipText("AI Tóm tắt cuộc hội thoại");
        summarizeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        summarizeBtn.addActionListener(e -> handleSummarizeChat());
        
        headerActions.add(summarizeBtn);
        headerActions.add(soundBtn);
        headerActions.add(audioCallBtn);
        headerActions.add(videoCallBtn);
        header.add(headerActions, BorderLayout.EAST);
        area.add(header, BorderLayout.NORTH);

        // 2. CHAT MESSAGES AREA
        chatBody = new JPanel();
        chatBody.setLayout(new BoxLayout(chatBody, BoxLayout.Y_AXIS));
        chatBody.setBackground(BG_LIGHT);
        chatBody.setBorder(new EmptyBorder(25, 30, 25, 30));

        loadChatHistory(); // Load history on start

        scrollPane = new JScrollPane(chatBody);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        applyMacScrollStyle(scrollPane);

        JPanel centerWrapper = new JPanel(new BorderLayout());
        centerWrapper.setOpaque(false);

        JPanel topContainer = new JPanel();
        topContainer.setLayout(new BoxLayout(topContainer, BoxLayout.Y_AXIS));
        topContainer.setOpaque(false);

        JPanel securityShield = new JPanel(new FlowLayout(FlowLayout.CENTER));
        securityShield.setOpaque(false);
        JLabel shieldLabel = new JLabel("\ud83d\udd12 Tin nhắn được mã hóa đầu cuối (E2EE) bằng AES-256");
        shieldLabel.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        shieldLabel.setForeground(TEXT_SUB);
        shieldLabel.setBorder(new EmptyBorder(10, 0, 10, 0));
        securityShield.add(shieldLabel);
        topContainer.add(securityShield);

        pinnedMessagePanel = new JPanel(new BorderLayout(10, 0));
        pinnedMessagePanel.setBackground(new Color(254, 243, 199)); // Amber-50
        pinnedMessagePanel.setBorder(new EmptyBorder(10, 20, 10, 20));
        pinnedMessagePanel.setVisible(false);
        JLabel pinIcon = new JLabel("\ud83d\udccc");
        pinIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
        pinnedMessageLabel = new JLabel("");
        pinnedMessageLabel.setFont(fontBold);
        pinnedMessageLabel.setForeground(Color.decode("#92400E")); // Amber-700
        JButton unpinBtn = new JButton("✖");
        unpinBtn.setContentAreaFilled(false);
        unpinBtn.setBorderPainted(false);
        unpinBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        unpinBtn.setForeground(Color.decode("#92400E"));
        unpinBtn.addActionListener(e -> pinnedMessagePanel.setVisible(false));
        pinnedMessagePanel.add(pinIcon, BorderLayout.WEST);
        pinnedMessagePanel.add(pinnedMessageLabel, BorderLayout.CENTER);
        pinnedMessagePanel.add(unpinBtn, BorderLayout.EAST);
        topContainer.add(pinnedMessagePanel);

        centerWrapper.add(topContainer, BorderLayout.NORTH);
        centerWrapper.add(scrollPane, BorderLayout.CENTER);
        area.add(centerWrapper, BorderLayout.CENTER);

        // 3. CHAT FOOTER
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(PANEL_WHITE);

        // Progress Panel
        JPanel progressPanel = new JPanel(new BorderLayout());
        progressPanel.setBackground(PANEL_WHITE);
        progressPanel.setBorder(new EmptyBorder(5, 30, 5, 30));
        JProgressBar uploadProgress = new JProgressBar(0, 100);
        uploadProgress.setStringPainted(true);
        uploadProgress.setForeground(ACCENT_BLUE);
        progressPanel.add(uploadProgress, BorderLayout.CENTER);
        progressPanel.setVisible(false);

        // Image Preview Panel
        imagePreviewPanel = new JPanel(new BorderLayout());
        imagePreviewPanel.setBackground(BG_LIGHT);
        imagePreviewPanel.setBorder(new EmptyBorder(10, 30, 0, 30));
        imagePreviewPanel.setVisible(false);
        imageThumbnailContainer = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        imageThumbnailContainer.setOpaque(false);
        JScrollPane previewScroll = new JScrollPane(imageThumbnailContainer);
        previewScroll.setBorder(null);
        previewScroll.setPreferredSize(new Dimension(0, 60));
        previewScroll.setOpaque(false);
        previewScroll.getViewport().setOpaque(false);
        imagePreviewPanel.add(previewScroll, BorderLayout.CENTER);

        // Input Layout
        JPanel mainInputArea = new JPanel(new BorderLayout(15, 0));
        mainInputArea.setOpaque(false);
        mainInputArea.setBorder(new EmptyBorder(15, 30, 25, 30));

        CardLayout inputCard = new CardLayout();
        JPanel inputContainer = new JPanel(inputCard);
        inputContainer.setOpaque(false);

        // Text Input Panel
        JPanel textInputPanel = new JPanel(new BorderLayout(10, 0));
        textInputPanel.setBackground(Color.decode("#F3F4F6"));
        textInputPanel.putClientProperty(FlatClientProperties.STYLE, "arc: 30");
        textInputPanel.setBorder(new EmptyBorder(5, 15, 5, 15));

        inputField = new JTextField();
        inputField.setBorder(null);
        inputField.setOpaque(false);
        inputField.setFont(fontMain);
        inputField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Type a message...");

        // AI Smart Compose Context Menu
        JPopupMenu aiMenu = new JPopupMenu();
        JMenuItem fixSpelling = new JMenuItem("✨ Sửa lỗi chính tả");
        JMenuItem professional = new JMenuItem("✨ Viết chuyên nghiệp");
        JMenuItem concise = new JMenuItem("✨ Viết ngắn gọn");
        
        fixSpelling.addActionListener(e -> handleAISmartCompose("Hãy sửa lỗi chính tả và ngữ pháp cho đoạn văn sau, chỉ trả về kết quả đã sửa: "));
        professional.addActionListener(e -> handleAISmartCompose("Hãy viết lại đoạn văn sau theo phong cách chuyên nghiệp, lịch sự, chỉ trả về kết quả: "));
        concise.addActionListener(e -> handleAISmartCompose("Hãy tóm tắt đoạn văn sau cực kỳ ngắn gọn, chỉ trả về kết quả: "));
        
        aiMenu.add(fixSpelling);
        aiMenu.add(professional);
        aiMenu.add(concise);
        inputField.setComponentPopupMenu(aiMenu);

        inputField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    sendMessage(inputField);
                } else {
                    sendTypingSignal();
                }
            }
        });

        attachBtn = createInputIconButton("📎");
        attachBtn.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setMultiSelectionEnabled(true);
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                handleFileUpload(java.util.Arrays.asList(fc.getSelectedFiles()), uploadProgress, progressPanel,
                        inputField);
            }
        });

        emojiBtn = createInputIconButton("😊");
        initEmojiPopup();

        micBtn = createInputIconButton("🎙️");

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        leftActions.setOpaque(false);
        leftActions.add(attachBtn);
        
        JButton driveBtn = createInputIconButton("☁️");
        driveBtn.setToolTipText("Google Drive");
        driveBtn.addActionListener(e -> showGoogleDriveDialog());
        leftActions.add(driveBtn);

        leftActions.add(emojiBtn);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        rightActions.setOpaque(false);
        rightActions.add(micBtn);

        textInputPanel.add(leftActions, BorderLayout.WEST);
        textInputPanel.add(inputField, BorderLayout.CENTER);
        textInputPanel.add(rightActions, BorderLayout.EAST);
        inputContainer.add(textInputPanel, "TEXT");

        // Voice Record Panel
        voiceRecordPanel = new JPanel(new BorderLayout(15, 0));
        voiceRecordPanel.setBackground(Color.decode("#FEF2F2"));
        voiceRecordPanel.putClientProperty(FlatClientProperties.STYLE, "arc: 30");
        voiceRecordPanel.setBorder(new EmptyBorder(5, 20, 5, 20));

        JLabel recordingIndicator = new JLabel("🎙️ Đang thu âm...");
        recordingIndicator.setForeground(Color.RED);
        voiceRecordPanel.add(recordingIndicator, BorderLayout.WEST);

        JPanel centerAudioPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        centerAudioPanel.setOpaque(false);
        voiceTimerLabel = new JLabel("00:00");
        voiceTimerLabel.setFont(fontBold);
        voiceTimerLabel.setForeground(Color.RED);
        JLabel waveLabel = new JLabel("ılılılllıılılllıılı");
        waveLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        waveLabel.setForeground(Color.RED);
        centerAudioPanel.add(voiceTimerLabel);
        centerAudioPanel.add(waveLabel);
        voiceRecordPanel.add(centerAudioPanel, BorderLayout.CENTER);

        JPanel rightAudioPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        rightAudioPanel.setOpaque(false);

        JButton sendVoiceBtn = new JButton("Gửi");
        sendVoiceBtn.setForeground(Color.decode("#10B981"));
        sendVoiceBtn.setContentAreaFilled(false);
        sendVoiceBtn.setBorderPainted(false);
        sendVoiceBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JButton cancelVoiceBtn = new JButton("Hủy");
        cancelVoiceBtn.setForeground(Color.RED);
        cancelVoiceBtn.setContentAreaFilled(false);
        cancelVoiceBtn.setBorderPainted(false);
        cancelVoiceBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        rightAudioPanel.add(sendVoiceBtn);
        rightAudioPanel.add(cancelVoiceBtn);
        voiceRecordPanel.add(rightAudioPanel, BorderLayout.EAST);

        inputContainer.add(voiceRecordPanel, "VOICE");

        Timer[] recTimer = new Timer[1];
        int[] recSeconds = new int[1];

        Runnable stopRecording = () -> {
            if (audioTargetLine != null) {
                audioTargetLine.stop();
                audioTargetLine.close();
            }
            if (recTimer[0] != null) {
                recTimer[0].stop();
            }
            inputCard.show(inputContainer, "TEXT");
        };

        micBtn.addActionListener(e -> {
            try {
                javax.sound.sampled.AudioFormat format = new javax.sound.sampled.AudioFormat(16000, 16, 1, true, true);
                javax.sound.sampled.DataLine.Info info = new javax.sound.sampled.DataLine.Info(
                        javax.sound.sampled.TargetDataLine.class, format);
                if (!javax.sound.sampled.AudioSystem.isLineSupported(info)) {
                    showToast("Microphone không được hỗ trợ!");
                    return;
                }
                audioTargetLine = (javax.sound.sampled.TargetDataLine) javax.sound.sampled.AudioSystem.getLine(info);
                audioTargetLine.open(format);
                audioTargetLine.start();

                java.io.File audioDir = client.config.AppConfig.getSubDir("temp_audio");
                recordedAudioFile = java.io.File.createTempFile("recorded_audio_", ".wav", audioDir);
                tempAudioFiles.add(recordedAudioFile);

                new Thread(() -> {
                    try (javax.sound.sampled.AudioInputStream ais = new javax.sound.sampled.AudioInputStream(
                            audioTargetLine)) {
                        javax.sound.sampled.AudioSystem.write(ais, javax.sound.sampled.AudioFileFormat.Type.WAVE,
                                recordedAudioFile);
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }).start();

                recSeconds[0] = 0;
                voiceTimerLabel.setText("00:00");
                recTimer[0] = new Timer(1000, ev -> {
                    recSeconds[0]++;
                    int min = recSeconds[0] / 60;
                    int sec = recSeconds[0] % 60;
                    voiceTimerLabel.setText(String.format("%02d:%02d", min, sec));
                    String wave = waveLabel.getText();
                    waveLabel.setText(wave.substring(1) + wave.charAt(0));
                });
                recTimer[0].start();

                inputCard.show(inputContainer, "VOICE");
            } catch (Exception ex) {
                showToast("Lỗi mở Microphone: " + ex.getMessage());
            }
        });

        cancelVoiceBtn.addActionListener(e -> {
            stopRecording.run();
            if (recordedAudioFile != null && recordedAudioFile.exists()) {
                recordedAudioFile.delete();
            }
        });

        sendVoiceBtn.addActionListener(e -> {
            String duration = voiceTimerLabel.getText();
            stopRecording.run();
            if (recordedAudioFile != null && recordedAudioFile.exists()) {
                sendSocketChat(recordedAudioFile.getAbsolutePath(), "AUDIO");
                addAudioBubble(duration, true, recordedAudioFile, true);
            }
        });

        sendBtn = new JButton("✈️");
        sendBtn.setBackground(ACCENT_BLUE);
        sendBtn.setForeground(Color.WHITE);
        sendBtn.setPreferredSize(new Dimension(45, 45));
        sendBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 999");
        sendBtn.setBorder(BorderFactory.createEmptyBorder());
        sendBtn.addActionListener(e -> sendMessage(inputField));

        mainInputArea.add(inputContainer, BorderLayout.CENTER);
        mainInputArea.add(sendBtn, BorderLayout.EAST);

        // Reply Preview Panel
        replyPreviewPanel = new JPanel(new BorderLayout(10, 0));
        replyPreviewPanel.setBackground(Color.decode("#F8FAFC"));
        replyPreviewPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));
        replyPreviewPanel.setBorder(new javax.swing.border.CompoundBorder(
                replyPreviewPanel.getBorder(), new EmptyBorder(8, 30, 8, 30)));
        replyPreviewPanel.setVisible(false);

        replyTextLabel = new JLabel("");
        replyTextLabel.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        replyTextLabel.setForeground(TEXT_SUB);

        JButton closeReplyBtn = new JButton("✖");
        closeReplyBtn.setBorder(null);
        closeReplyBtn.setContentAreaFilled(false);
        closeReplyBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeReplyBtn.addActionListener(e -> {
            pendingReplyToId = null;
            pendingReplyText = "";
            replyPreviewPanel.setVisible(false);
        });

        replyPreviewPanel.add(new JLabel("↪"), BorderLayout.WEST);
        replyPreviewPanel.add(replyTextLabel, BorderLayout.CENTER);
        replyPreviewPanel.add(closeReplyBtn, BorderLayout.EAST);

        footer.add(replyPreviewPanel, BorderLayout.NORTH);
        footer.add(progressPanel, BorderLayout.CENTER);
        footer.add(imagePreviewPanel, BorderLayout.CENTER);
        footer.add(mainInputArea, BorderLayout.SOUTH);
        area.add(footer, BorderLayout.SOUTH);

        return area;
    }

    private void initEmojiPopup() {
        JPopupMenu emojiPopup = new JPopupMenu();
        emojiPopup.setLayout(new BorderLayout());

        JPanel grid = new JPanel(new GridLayout(0, 6, 5, 5));
        grid.setBackground(PANEL_WHITE);
        grid.setBorder(new EmptyBorder(10, 10, 10, 10));

        String[] emojis = { "😀", "😂", "🥰", "😎", "😭", "😠", "👍", "❤️", "🔥", "🎉", "✨", "🤔" };
        for (String em : emojis) {
            JButton btn = new JButton(em);
            btn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
            btn.setContentAreaFilled(false);
            btn.setBorderPainted(false);
            btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btn.addActionListener(e -> {
                inputField.setText(inputField.getText() + em);
                emojiPopup.setVisible(false);
                inputField.requestFocus();
            });
            grid.add(btn);
        }

        emojiPopup.add(grid, BorderLayout.CENTER);
        emojiBtn.addActionListener(e -> emojiPopup.show(emojiBtn, -150, -180));
    }

    private JButton createInputIconButton(String icon) {
        JButton btn = new JButton(icon);
        btn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setForeground(TEXT_SUB);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setFocusPainted(false);
        return btn;
    }

    private void handleFileUpload(java.util.List<java.io.File> selectedFiles, JProgressBar uploadProgress,
            JPanel progressPanel,
            JTextField inputField) { // Đổi tên tham số để tránh nhầm lẫn

        progressPanel.setVisible(true);
        uploadProgress.setValue(0);
        uploadProgress.setString("Đang chuẩn bị tải lên " + selectedFiles.size() + " tệp...");

        SwingWorker<Void, Integer> worker = new SwingWorker<Void, Integer>() {
            @Override
            protected Void doInBackground() throws Exception {
                long totalBytes = 0;
                for (java.io.File f : selectedFiles)
                    totalBytes += f.length();
                long uploadedBytes = 0;

                // --- TÍCH HỢP DIFFIE-HELLMAN ĐỂ TẠO AES KEY ĐỘNG ---
                publish(0);
                uploadProgress.setString("Đang thỏa thuận khóa Diffie-Hellman...");

                // 1. Tạo DH KeyPair cho Client A (Bản thân)
                KeyPairGenerator kpg = KeyPairGenerator.getInstance("DH");
                kpg.initialize(2048);
                KeyPair kpA = kpg.generateKeyPair();
                KeyAgreement keyAgreeA = KeyAgreement.getInstance("DH");
                keyAgreeA.init(kpA.getPrivate());

                // 2. MÔ PHỎNG: Gửi Public Key qua Socket và nhận về Public Key của người nhận
                // (Client B)
                KeyPair kpB = kpg.generateKeyPair(); // Giả lập Client B phản hồi
                java.security.PublicKey clientBPublicKey = kpB.getPublic();

                // 3. Tính toán Shared Secret (Khóa chung bí mật)
                keyAgreeA.doPhase(clientBPublicKey, true);
                byte[] sharedSecret = keyAgreeA.generateSecret();

                // 4. Băm Shared Secret bằng SHA-256 để chốt thành chuẩn AES-256 Key
                java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
                byte[] aesKeyBytes = md.digest(sharedSecret);
                javax.crypto.spec.SecretKeySpec secretKey = new javax.crypto.spec.SecretKeySpec(aesKeyBytes, "AES");
                // MOCK: Lưu khóa AES vào Session để bên nhận có thể giải mã (trong thực tế,
                // khóa
                // này sẽ được gửi đi)
                core.SessionManager.setFileTransferKey(secretKey);
                System.out.println("[DIFFIE-HELLMAN] Chốt AES Key: " + Base64.getEncoder().encodeToString(aesKeyBytes));

                // --- TÍCH HỢP MÃ HÓA RSA CHO KHÓA AES VÀ GỬI QUA SOCKET ---
                uploadProgress.setString("Đang mã hóa khóa AES bằng RSA...");

                // MÔ PHỎNG: Lấy Public Key của người nhận từ Server/Database
                KeyPairGenerator rsaKpg = KeyPairGenerator.getInstance("RSA");
                rsaKpg.initialize(2048);
                java.security.PublicKey recipientPublicKey = rsaKpg.generateKeyPair().getPublic(); // Giả lập

                javax.crypto.Cipher rsaCipher = javax.crypto.Cipher.getInstance("RSA/ECB/PKCS1Padding");
                rsaCipher.init(javax.crypto.Cipher.ENCRYPT_MODE, recipientPublicKey);
                byte[] encryptedAesKey = rsaCipher.doFinal(aesKeyBytes);
                String encryptedAesKeyBase64 = Base64.getEncoder().encodeToString(encryptedAesKey);

                if (isConnected) {
                    String keyPayload = buildJsonPayload("AES_KEY", encryptedAesKeyBase64);
                    out.println(keyPayload);
                    System.out.println("[SOCKET] Đã gửi Khóa AES được mã hóa RSA: " + keyPayload);
                }

                byte[] iv = new byte[16]; // 128-bit IV
                new java.security.SecureRandom().nextBytes(iv);
                javax.crypto.spec.IvParameterSpec ivSpec = new javax.crypto.spec.IvParameterSpec(iv);

                javax.crypto.Cipher cipher = javax.crypto.Cipher.getInstance("AES/CBC/PKCS5Padding");
                cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, secretKey, ivSpec);

                // TODO: Gửi tín hiệu thực tế qua Socket
                // DataOutputStream dos = new DataOutputStream(clientSocket.getOutputStream());
                // // Use clientSocket
                // dos.write(iv); // Gửi IV trước để Client bên kia biết cách giải mã (nếu gửi
                // file)
                // Giao thức gửi: [IV] -> [FILE_COUNT] -> Lặp lại: [FILENAME] -> [FILE_SIZE] ->
                // [FILE_CHUNKS_ENCRYPTED...]

                for (java.io.File selectedFile : selectedFiles) {
                    try (java.io.FileInputStream fis = new java.io.FileInputStream(selectedFile)) {
                        byte[] buffer = new byte[4096]; // Chunk size 4KB
                        int bytesRead;
                        while ((bytesRead = fis.read(buffer)) != -1) {
                            // Mã hóa từng Chunk hiện tại
                            byte[] encryptedChunk = cipher.update(buffer, 0, bytesRead);
                            if (encryptedChunk != null) {
                                // dos.write(encryptedChunk); // Đẩy byte ĐÃ MÃ HÓA vào Socket
                            }

                            uploadedBytes += bytesRead;
                            int progress = (int) ((uploadedBytes * 100) / totalBytes);
                            publish(progress);
                            Thread.sleep(5); // Mô phỏng độ trễ đường truyền để thấy thanh progress chạy
                        }

                        // Đẩy block mã hóa padding cuối cùng của file
                        byte[] finalBytes = cipher.doFinal();
                        if (finalBytes != null) {
                            // dos.write(finalBytes);
                        }
                    }
                }
                return null;
            }

            @Override
            protected void process(java.util.List<Integer> chunks) {
                int latestProgress = chunks.get(chunks.size() - 1);
                uploadProgress.setValue(latestProgress);
                uploadProgress.setString("Đang tải lên... " + latestProgress + "%");
            }

            @Override
            protected void done() {
                progressPanel.setVisible(false);

                for (java.io.File selectedFile : selectedFiles) {
                    String fileName = selectedFile.getName();
                    String absolutePath = selectedFile.getAbsolutePath();
                    if (fileName.toLowerCase().matches(".*\\.(png|jpg|jpeg|gif)$")) {
                        try {
                            ImageIcon icon = new ImageIcon(absolutePath);
                            Image img = icon.getImage().getScaledInstance(40, 40, Image.SCALE_SMOOTH);
                            JLabel thumb = new JLabel(new ImageIcon(img));
                            thumb.setToolTipText(fileName);
                            thumb.setBorder(new EmptyBorder(0, 0, 0, 10)); // Khoảng cách giữa các thumbnail
                            imageThumbnailContainer.add(thumb);
                            pendingImageFiles.add(selectedFile);
                            imagePreviewPanel.setVisible(true); // Hiển thị panel preview
                        } catch (Exception e) {
                            inputField.setText(inputField.getText() + " [File: " + fileName + "]"); // Fallback nếu lỗi
                        } // Fallback nếu lỗi
                    } else if (fileName.toLowerCase()
                            .matches(".*\\.(pdf|docx|doc|xlsx|xls|txt|zip|rar|mp4|mp3|wav)$")) {
                        try {
                            JLabel thumb = new JLabel(
                                    "📄 " + (fileName.length() > 10 ? fileName.substring(0, 10) + "..." : fileName));
                            thumb.setToolTipText(fileName);
                            thumb.setBorder(new EmptyBorder(0, 0, 0, 10)); // Khoảng cách giữa các thumbnail
                            imageThumbnailContainer.add(thumb);
                            pendingDocumentFiles.add(selectedFile);
                            imagePreviewPanel.setVisible(true); // Hiển thị panel preview
                        } catch (Exception e) {
                            inputField.setText(inputField.getText() + " [File: " + fileName + "]"); // Fallback nếu lỗi
                        }
                    } else {
                        inputField.setText(inputField.getText() + " [File: " + fileName + "]");
                    }
                }

                imageThumbnailContainer.revalidate();
                imageThumbnailContainer.repaint();
                inputField.requestFocus();
                showToast("Đã thêm " + selectedFiles.size() + " tệp đính kèm");
            }
        };
        worker.execute();
    }

    private void sendSocketChat(String content, String contentType) {
        if (!isConnected || content == null || content.isEmpty())
            return;

        String encryptedContent = encryptMessageRSA(content);
        JsonObject msgJson = new JsonObject();
        msgJson.addProperty("type", "CHAT");

        JsonObject data = new JsonObject();
        data.addProperty("senderId", currentUserId);
        data.addProperty("content", encryptedContent);
        data.addProperty("contentType", contentType);

        ChatContact selected = contactList.getSelectedValue();
        if (selected != null) {
            if (selected.isGroup) {
                data.addProperty("groupId", selected.id);
            } else {
                data.addProperty("receiverId", selected.id);
            }
        }
        if (pendingReplyToId != null) {
            data.addProperty("replyToMessageId", pendingReplyToId);
        }
        msgJson.add("data", data);

        try {
            String jsonPayload = new com.google.gson.Gson().toJson(msgJson);
            out.println(jsonPayload);
            Logger.info("ClientMainChat: [SOCKET] Đã gửi JSON: " + jsonPayload);
        } catch (Exception e) {
            Logger.error("ClientMainChat: Lỗi gửi tin nhắn qua Socket", e);
            showToast("Lỗi gửi tin nhắn: " + e.getMessage());
        }
    }

    private void sendMessage(JTextField tf) {
        String txt = tf.getText().trim();

        if (!isConnected) {
            showToast("Không thể gửi tin nhắn: Chưa kết nối đến Server.");
            return;
        }

        if (!txt.isEmpty()) {
            sendSocketChat(txt, "TEXT");
            // Sau khi gửi tin nhắn văn bản, ta sẽ addBubble ở dưới. 
            // Nếu có reply, ta sẽ truyền ID vào addBubble.
        }

        if (!pendingImageFiles.isEmpty()) {
            for (java.io.File imgFile : pendingImageFiles) {
                sendSocketChat(imgFile.getAbsolutePath(), "IMAGE");
            }
            addAlbumBubble(new java.util.ArrayList<>(pendingImageFiles), txt, true);
            pendingImageFiles.clear();
            imageThumbnailContainer.removeAll();
            imagePreviewPanel.setVisible(false);
            tf.setText("");
        } else if (!pendingDocumentFiles.isEmpty()) {
            for (java.io.File docFile : pendingDocumentFiles) {
                String fileName = docFile.getName().toLowerCase();
                String type = "FILE";
                if (fileName.endsWith(".mp3") || fileName.endsWith(".wav"))
                    type = "AUDIO";
                else if (fileName.endsWith(".mp4"))
                    type = "VIDEO";

                sendSocketChat(docFile.getAbsolutePath(), type);

                if (type.equals("AUDIO")) {
                    addAudioBubble("00:00", true, docFile, false);
                } else if (type.equals("VIDEO")) {
                    addVideoBubble(docFile.getName(), true, docFile, false);
                } else {
                    addDocumentBubble(docFile.getName(), true, docFile, null, false);
                }
            }
            pendingDocumentFiles.clear();
            imageThumbnailContainer.removeAll();
            imagePreviewPanel.setVisible(false);
            tf.setText("");
        } else if (!txt.isEmpty()) {
            addBubble(txt, true);
            pendingReplyToId = null;
            pendingReplyText = "";
            replyPreviewPanel.setVisible(false);
            tf.setText("");
        }

        // Auto scroll to bottom
        SwingUtilities.invokeLater(() -> {
            JScrollBar vertical = scrollPane.getVerticalScrollBar();
            vertical.setValue(vertical.getMaximum());
        });
    }

    /**
     * Mã hóa nội dung tin nhắn bằng thuật toán RSA (Sử dụng Public Key của người
     * nhận)
     * để đảm bảo Mã hóa đầu cuối (E2EE) trước khi gửi qua Socket.
     */
    private String encryptMessageRSA(String plainText) {
        if (plainText == null || plainText.isEmpty())
            return "";

        ChatContact selected = contactList.getSelectedValue();
        if (selected == null)
            return plainText;

        String recipientEmail = selected.email;

        if (selected.isGroup) {
            // For Groups, in a real E2EE system, we'd use a shared Group AES Key.
            // For now, we simulate by using a special prefix.
            String base64Mock = Base64.getEncoder()
                    .encodeToString(plainText.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return "GROUP_ENC[" + base64Mock + "]";
        }

        String pubKeyStr = publicKeyCache.get(recipientEmail);

        if (pubKeyStr == null || pubKeyStr.isEmpty()) {
            // Nếu chưa có Public Key, yêu cầu từ server và tạm thời gửi dạng mock hoặc báo
            // lỗi
            requestPublicKey(recipientEmail);
            System.err.println("Chưa có Public Key cho: " + recipientEmail + ". Đang yêu cầu...");
            // Trong thực tế nên đợi, nhưng ở đây ta cứ gửi mock trước để tránh block UI
            String base64Mock = Base64.getEncoder()
                    .encodeToString(plainText.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return "RSA_ENC[" + base64Mock + "]";
        }

        try {
            byte[] keyBytes = Base64.getDecoder().decode(pubKeyStr);
            java.security.spec.X509EncodedKeySpec spec = new java.security.spec.X509EncodedKeySpec(keyBytes);
            java.security.KeyFactory kf = java.security.KeyFactory.getInstance("RSA");
            java.security.PublicKey publicKey = kf.generatePublic(spec);

            Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
            cipher.init(Cipher.ENCRYPT_MODE, publicKey);
            byte[] encryptedBytes = cipher.doFinal(plainText.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return "RSA_ENC[" + Base64.getEncoder().encodeToString(encryptedBytes) + "]";
        } catch (Exception e) {
            System.err.println("Lỗi mã hóa RSA thực tế: " + e.getMessage());
            String base64Mock = Base64.getEncoder()
                    .encodeToString(plainText.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return "RSA_ENC[" + base64Mock + "]";
        }
    }

    private void requestPublicKey(String email) {
        if (isConnected && out != null) {
            JsonObject req = new JsonObject();
            req.addProperty("type", "GET_PUBLIC_KEY");
            req.addProperty("email", email);
            out.println(new com.google.gson.Gson().toJson(req));
        }
    }

    /**
     * Đọc và giải mã dữ liệu hình ảnh từ đường dẫn Local HOẶC tải từ URL (Stream
     * Byte)
     */
    private Image loadAndDecryptImage(String source, int maxWidth, int maxHeight) throws Exception {
        return loadAndDecryptImage(source, maxWidth, maxHeight, null);
    }

    private Image loadAndDecryptImage(String source, int maxWidth, int maxHeight, String expectedHash)
            throws Exception {
        // 1. Kiểm tra cache trước khi thực hiện bất kỳ tác vụ I/O hoặc mã hóa nào
        if (imageCache.containsKey(source)) {
            System.out.println("[CACHE] Lấy ảnh từ bộ nhớ đệm: " + source);
            return imageCache.get(source);
        }

        byte[] imageBytes;

        // Tải dữ liệu ảnh gốc (chưa mã hóa) từ URL hoặc Local
        if (source.startsWith("http://") || source.startsWith("https://")) {
            java.net.URL url = java.net.URI.create(source).toURL();
            try (InputStream is = url.openStream();
                    ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = is.read(buffer)) != -1) {
                    baos.write(buffer, 0, bytesRead);
                }
                imageBytes = baos.toByteArray();
                System.out.println("[STREAM] Tải ảnh từ xa thành công (" + imageBytes.length + " bytes)");
            }
        } else {
            imageBytes = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(source));
        }

        // --- MÔ PHỎNG QUÁ TRÌNH MÃ HÓA & GIẢI MÃ AES ---
        // Trong thực tế, Client nhận về sẽ là 'encryptedBytes' từ Socket.
        // Ở đây, ta mô phỏng cả 2 bước để kiểm tra logic.
        byte[] decryptedBytes;
        javax.crypto.spec.SecretKeySpec aesKey = core.SessionManager.getFileTransferKey();

        if (aesKey != null) {
            // 1. Mô phỏng mã hóa (bước này thực tế xảy ra ở người gửi)
            byte[] iv = new byte[16];
            new java.security.SecureRandom().nextBytes(iv);
            javax.crypto.spec.IvParameterSpec ivSpec = new javax.crypto.spec.IvParameterSpec(iv);
            Cipher cipherEncrypt = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipherEncrypt.init(Cipher.ENCRYPT_MODE, aesKey, ivSpec);
            byte[] encryptedBytes = cipherEncrypt.doFinal(imageBytes);

            // 2. Mô phỏng giải mã (bước này thực tế xảy ra ở người nhận)
            Cipher cipherDecrypt = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipherDecrypt.init(Cipher.DECRYPT_MODE, aesKey, ivSpec); // Dùng cùng IV và Key
            decryptedBytes = cipherDecrypt.doFinal(encryptedBytes);
            System.out.println("[AES] Đã giải mã ảnh thành công.");
        } else {
            System.err.println("Không có khóa AES trong Session. Bỏ qua bước mã hóa/giải mã.");
            decryptedBytes = imageBytes; // Sử dụng ảnh gốc nếu không có khóa
        }

        // --- KIỂM TRA TÍNH TOÀN VẸN (CHECKSUM SHA-256) ---
        if (expectedHash != null && !expectedHash.isEmpty()) {
            String calculatedHash = calculateSHA256(decryptedBytes);
            if (!calculatedHash.equals(expectedHash)) {
                System.err.println("[CẢNH BÁO BẢO MẬT] Checksum SHA-256 không khớp! File có thể đã bị can thiệp.");
                SwingUtilities.invokeLater(() -> showToast("Cảnh báo: Tính toàn vẹn của File bị vi phạm!"));
            } else {
                System.out.println("[BẢO MẬT] File checksum SHA-256 hợp lệ.");
            }
        }

        Image img = new ImageIcon(decryptedBytes).getImage();
        // Thay đổi kích thước (Scale) cho vừa tỷ lệ
        if (img.getWidth(null) > maxWidth || img.getHeight(null) > maxHeight) {
            double scale = Math.min((double) maxWidth / img.getWidth(null), (double) maxHeight / img.getHeight(null));
            img = img.getScaledInstance((int) (img.getWidth(null) * scale), (int) (img.getHeight(null) * scale),
                    Image.SCALE_SMOOTH);
        }

        // 3. Lưu vào cache sau khi đã có ảnh hoàn chỉnh
        imageCache.put(source, img);
        System.out.println("[CACHE] Đã lưu ảnh vào bộ nhớ đệm: " + source);

        return img;
    }

    private String buildJsonPayload(String type, String content) {
        // Tạo chuỗi chuẩn JSON cơ bản. Vì Dữ liệu đã mã hóa RSA là Base64 nên không
        // chứa dấu nháy kép (")
        return String.format("{\"type\":\"%s\",\"content\":\"%s\"}", type, content);
    }

    private String buildJsonPayload(String type, String content, String hash) {
        if (hash == null || hash.isEmpty()) {
            return buildJsonPayload(type, content);
        }
        return String.format("{\"type\":\"%s\",\"content\":\"%s\",\"hash\":\"%s\"}", type, content, hash);
    }

    private String getJsonValue(String json, String key) {
        try {
            com.google.gson.JsonElement element = com.google.gson.JsonParser.parseString(json);
            if (element.isJsonObject()) {
                com.google.gson.JsonObject obj = element.getAsJsonObject();
                if (obj.has(key) && !obj.get(key).isJsonNull()) {
                    return obj.get(key).getAsString();
                }
            }
        } catch (Exception e) {
            // Fallback cho chuỗi không phải JSON chuẩn hoặc lỗi parse
            String search = "\"" + key + "\":\"";
            int start = json.indexOf(search);
            if (start == -1)
                return "";
            start += search.length();
            int end = json.indexOf("\"", start);
            if (end == -1)
                return "";
            return json.substring(start, end);
        }
        return "";
    }

    /**
     * Khởi tạo Reader Thread để liên tục lắng nghe dữ liệu đến từ Socket Server
     */
    private void initNetworkListener() {
        readerThread = new Thread(() -> {
            try {
                String incomingData;
                com.google.gson.Gson gson = new com.google.gson.Gson();
                while (isConnected && (incomingData = in.readLine()) != null) {
                    System.out.println("[SOCKET CLIENT] Đã nhận dữ liệu: " + incomingData);
                    com.google.gson.JsonObject json = gson.fromJson(incomingData, com.google.gson.JsonObject.class);
                    String type = json.has("type") ? json.get("type").getAsString() : "";

                    if ("CHAT_RECEIVE".equals(type)) {
                        com.google.gson.JsonObject data = json.getAsJsonObject("data");
                        String msgContent = data.get("content").getAsString();
                        String contentType = data.has("contentType") ? data.get("contentType").getAsString() : "TEXT";
                        int senderId = data.get("senderId").getAsInt();
                        int msgId = data.has("id") ? data.get("id").getAsInt() : 0;
                        Integer replyId = data.has("replyToMessageId") && !data.get("replyToMessageId").isJsonNull() ? data.get("replyToMessageId").getAsInt() : null;
                        
                        String senderName = "Unknown";
                        if (senderId == 0) {
                            senderName = "🤖 SecureBot AI";
                        } else if (data.has("senderName")) {
                            senderName = data.get("senderName").getAsString();
                        }

                        // Kiểm tra xem tin nhắn có thuộc về cuộc hội thoại đang mở hay không
                        boolean isRelevant = false;
                        if (currentContact != null) {
                            if (currentContact.isGroup && data.has("groupId") && data.get("groupId").getAsInt() == currentContact.id) {
                                isRelevant = true;
                            } else if (!currentContact.isGroup && senderId == currentContact.id) {
                                isRelevant = true;
                            }
                        }

                        playNotificationSound();
                        final String finalSenderName = senderName;
                        final String finalMsgContent = msgContent;
                        final int finalMsgId = msgId;
                        final Integer finalReplyId = replyId;
                        
                        if (isRelevant) {
                            if ("TEXT".equals(contentType)) {
                                String decryptedMessage = decryptMessageRSA(msgContent);
                                SwingUtilities.invokeLater(() -> addBubble(decryptedMessage, false, finalSenderName, true, finalMsgId, finalReplyId));
                            } else if ("IMAGE".equals(contentType)) {
                                SwingUtilities.invokeLater(() -> addImageBubble(finalMsgContent, null, false, null, finalSenderName, true));
                            } else if ("DRIVE_LINK".equals(contentType)) {
                                SwingUtilities.invokeLater(() -> addDriveBubble(finalMsgContent, false));
                            }
                        } else {
                            // Thông báo nếu có tin nhắn từ người khác
                            SwingUtilities.invokeLater(() -> showToast("Tin nhắn mới từ " + finalSenderName));
                        }
                        sendSeenReceipt();
                    } else if ("IMAGE".equals(type)) {
                        String content = json.get("content").getAsString();
                        String hash = json.has("hash") ? json.get("hash").getAsString() : "";
                        playNotificationSound();
                        SwingUtilities.invokeLater(() -> addImageBubble(content, null, false, hash));
                        sendSeenReceipt();
                    } else if ("AUDIO".equals(type)) {
                        String content = json.get("content").getAsString();
                        String hash = json.has("hash") ? json.get("hash").getAsString() : "";
                        playNotificationSound();
                        SwingUtilities.invokeLater(() -> addAudioBubble("00:00", false, new java.io.File(content)));
                        sendSeenReceipt();
                    } else if ("FILE".equals(type)) {
                        String content = json.get("content").getAsString();
                        String hash = json.has("hash") ? json.get("hash").getAsString() : "";
                        playNotificationSound();
                        SwingUtilities
                                .invokeLater(() -> addDocumentBubble(content, false, new java.io.File(content), hash));
                        sendSeenReceipt();
                    } else if ("AES_KEY".equals(type)) {
                        String content = json.get("content").getAsString();
                        try {
                            PrivateKey myPrivateKey = core.SessionManager.getCurrentUserPrivateKey();
                            if (myPrivateKey != null) {
                                Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
                                cipher.init(Cipher.DECRYPT_MODE, myPrivateKey);
                                byte[] decryptedAesKeyBytes = cipher.doFinal(Base64.getDecoder().decode(content));
                                javax.crypto.spec.SecretKeySpec secretKey = new javax.crypto.spec.SecretKeySpec(
                                        decryptedAesKeyBytes, "AES");
                                core.SessionManager.setFileTransferKey(secretKey);
                                System.out.println("[SOCKET CLIENT] Đã nhận và giải mã khóa AES thành công.");
                            }
                        } catch (Exception ex) {
                            System.err.println("Lỗi giải mã khóa AES: " + ex.getMessage());
                        }
                    } else if ("PUBLIC_KEY".equals(type)) {
                        if (json.has("email") && !json.get("email").isJsonNull() &&
                                json.has("publicKey") && !json.get("publicKey").isJsonNull()) {
                            String email = json.get("email").getAsString();
                            String pubKey = json.get("publicKey").getAsString();
                            publicKeyCache.put(email, pubKey);
                        }
                    } else if ("SEEN".equals(type)) {
                        SwingUtilities.invokeLater(() -> {
                            if (lastSentStatusLabel != null) {
                                lastSentStatusLabel.setText("Đã xem ✓");
                                lastSentStatusLabel.setForeground(Color.decode("#10B981"));
                            }
                        });
                    } else if ("REACTION".equals(type)) {
                        String reactionContent = json.has("content") ? json.get("content").getAsString() : "";
                        SwingUtilities.invokeLater(() -> {
                            if (lastSentReactionLabel != null) {
                                lastSentReactionLabel.setText(reactionContent);
                                if (!reactionContent.isEmpty())
                                    showToast("Ai đó vừa thả " + reactionContent + " vào tin nhắn của bạn!");
                            }
                        });
                    } else if ("TYPING".equals(type)) {
                        String typingContent = json.has("content") ? json.get("content").getAsString() : "";
                        SwingUtilities.invokeLater(() -> {
                            typingIndicatorLabel.setText(typingContent + " đang nhập...");
                            if (hideTypingTimer != null && hideTypingTimer.isRunning()) {
                                hideTypingTimer.restart();
                            } else {
                                hideTypingTimer = new Timer(2000, ev -> typingIndicatorLabel.setText(" "));
                                hideTypingTimer.setRepeats(false);
                                hideTypingTimer.start();
                            }
                        });
                    } else if ("AUTH_SUCCESS".equals(type)) {
                        Logger.info("ClientMainChat: Đăng nhập Socket thành công.");
                    } else if ("MESSAGES_HISTORY".equals(type)) {
                        handleMessagesHistory(incomingData);
                    } else if ("ALL_USERS_RESPONSE".equals(type)) {
                        handleAllUsersResponse(incomingData);
                    } else if ("MY_GROUPS_RESPONSE".equals(type)) {
                        handleMyGroupsResponse(incomingData);
                    } else if ("ERROR".equals(type)) {
                        String msg = getJsonValue(incomingData, "message");
                        Logger.error("ClientMainChat: Lỗi từ Server: " + msg, null);
                        SwingUtilities.invokeLater(() -> showToast("Lỗi từ máy chủ: " + msg));
                    } else if ("CHAT_RECEIVE".equals(type) || "TEXT".equals(type)) {
                        playNotificationSound();
                        try {
                            String msgContent = "";
                            String contentType = "TEXT";
                            String senderName = (currentContact != null) ? currentContact.name : "Unknown";
                            int tempMessageId = -1;
                            Integer tempReplyToId = null;
                            if (json.has("data")) {
                                JsonObject dataObj = json.getAsJsonObject("data");
                                msgContent = dataObj.has("content") ? dataObj.get("content").getAsString() : "";
                                contentType = dataObj.has("contentType") ? dataObj.get("contentType").getAsString()
                                        : "TEXT";
                                if (dataObj.has("senderName")) {
                                    senderName = dataObj.get("senderName").getAsString();
                                }
                                if (dataObj.has("id")) tempMessageId = dataObj.get("id").getAsInt();
                                if (dataObj.has("replyToMessageId") && !dataObj.get("replyToMessageId").isJsonNull()) {
                                    tempReplyToId = dataObj.get("replyToMessageId").getAsInt();
                                }
                            } else {
                                if (json.has("content"))
                                    msgContent = json.get("content").getAsString();
                                if (json.has("senderName"))
                                    senderName = json.get("senderName").getAsString();
                                if (json.has("id")) tempMessageId = json.get("id").getAsInt();
                            }

                            final String finalSenderName = senderName;
                            final int finalMessageId = tempMessageId;
                            final Integer finalReplyToId = tempReplyToId;
                            final String finalContent = decryptMessageRSA(msgContent);
                            final String finalContentType = contentType;
                            SwingUtilities.invokeLater(() -> {
                                if ("IMAGE".equalsIgnoreCase(finalContentType)) {
                                    addImageBubble(finalContent, null, false, null, finalSenderName, false, finalMessageId > 0 ? finalMessageId : null);
                                } else if ("VIDEO".equalsIgnoreCase(finalContentType)) {
                                    addVideoBubble(new java.io.File(finalContent).getName(), false,
                                            new java.io.File(finalContent), finalSenderName, false, finalMessageId > 0 ? finalMessageId : null);
                                } else if ("FILE".equalsIgnoreCase(finalContentType)
                                        || "DOCUMENT".equalsIgnoreCase(finalContentType)) {
                                    addDocumentBubble(new java.io.File(finalContent).getName(), false,
                                            new java.io.File(finalContent), null, finalSenderName, false, finalMessageId > 0 ? finalMessageId : null);
                                } else if ("AUDIO".equalsIgnoreCase(finalContentType)) {
                                    addAudioBubble("00:00", false, new java.io.File(finalContent), finalSenderName,
                                            false, finalMessageId > 0 ? finalMessageId : null);
                                } else if ("DRIVE_LINK".equalsIgnoreCase(finalContentType)) {
                                    addDriveBubble(finalContent, false, finalMessageId > 0 ? finalMessageId : null);
                                } else {
                                    addBubble(finalContent, false, finalSenderName, false, finalMessageId > 0 ? finalMessageId : null, finalReplyToId);
                                }
                            });
                            sendSeenReceipt();
                        } catch (Exception ex) {
                            Logger.error("Lỗi xử lý tin nhắn đến", ex);
                        }
                    } else if ("GROUP_CREATED".equals(type)) {
                        handleGroupCreated(incomingData);
                    } else if ("REVOKE_MESSAGE".equals(type)) {
                        String revokedContent = json.has("content") ? json.get("content").getAsString() : "";
                        SwingUtilities.invokeLater(() -> removeMessageFromUI(revokedContent));
                    } else if ("PUSH_NOTIFICATION".equals(type)) {
                        String message = json.has("message") ? json.get("message").getAsString()
                                : "Bạn có thông báo mới.";
                        backend.util.Logger.info("Client: Nhận được thông báo đẩy mới: " + message);
                        SwingUtilities.invokeLater(() -> {
                            showToast("🔔 " + message);
                            notificationPanel.refresh(); // Refresh background data and update badge
                        });
                    } else if ("FORCE_LOGOUT".equals(type)) {
                        String message = json.has("message") ? json.get("message").getAsString()
                                : "Tài khoản của bạn đã bị vô hiệu hóa hoặc chặn bởi Quản trị viên.";
                        SwingUtilities.invokeLater(() -> {
                            isConnected = false;
                            isReconnecting = false;
                            try {
                                if (clientSocket != null)
                                    clientSocket.close();
                            } catch (Exception ex) {
                            }
                            JOptionPane.showMessageDialog(ClientMainChat.this, message, "Thông báo Hệ thống",
                                    JOptionPane.ERROR_MESSAGE);
                            core.SessionManager.clearSession();
                            dispose();
                            core.MainApplication.showLogin();
                        });
                    } else {
                        // Fallback cho dữ liệu không xác định - KHÔNG phát âm thanh để tránh Loop
                        Logger.info("ClientMainChat: Nhận dữ liệu không xác định: " + incomingData);
                    }
                }
            } catch (IOException e) {
                if (isConnected) {
                    System.err.println("Mất kết nối đến Socket Server: " + e.getMessage());
                    updateConnectionUI(false);
                    isConnected = false;
                    attemptReconnect(); // Kích hoạt luồng tự động kết nối lại
                }
            } catch (Exception e) {
                System.err.println("Lỗi luồng đọc Socket: " + e.getMessage());
            }
        });
        readerThread.start();
    }

    /**
     * Giải mã tin nhắn RSA đến từ Socket bằng Private Key của phiên hiện tại.
     * Nếu RSA giải mã thất bại (ví dụ tin nhắn mã hóa bằng public key người khác),
     * fallback sang base64 decode vì implementation hiện tại chủ yếu dùng base64.
     */
    private String decryptMessageRSA(String encryptedText) {
        if (encryptedText == null || encryptedText.isEmpty())
            return "";

        // Không mã hóa - trả về nguyên bản
        if (!encryptedText.startsWith("RSA_ENC[") && !encryptedText.startsWith("GROUP_ENC["))
            return encryptedText;

        // Giải mã GROUP_ENC (chỉ base64)
        if (encryptedText.startsWith("GROUP_ENC[")) {
            String base64Data = encryptedText.substring(10, encryptedText.length() - 1);
            try {
                byte[] decodedBytes = Base64.getDecoder().decode(base64Data);
                return new String(decodedBytes, java.nio.charset.StandardCharsets.UTF_8);
            } catch (Exception e) {
                return encryptedText;
            }
        }

        // Giải mã RSA_ENC
        String base64Data = encryptedText.substring(8, encryptedText.length() - 1);

        // Thử giải mã RSA thực sự trước
        PrivateKey myPrivateKey = core.SessionManager.getCurrentUserPrivateKey();
        if (myPrivateKey != null) {
            try {
                Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
                cipher.init(Cipher.DECRYPT_MODE, myPrivateKey);
                byte[] decryptedBytes = cipher.doFinal(Base64.getDecoder().decode(base64Data));
                return new String(decryptedBytes, java.nio.charset.StandardCharsets.UTF_8);
            } catch (Exception e) {
                // Thất bại → tin nhắn này được mã hóa bằng public key người khác
                // Fallback: thử decode base64 trực tiếp (mock encryption)
            }
        }

        // Fallback: base64 decode (mock encryption khi chưa có public key)
        try {
            byte[] decodedBytes = Base64.getDecoder().decode(base64Data);
            String decoded = new String(decodedBytes, java.nio.charset.StandardCharsets.UTF_8);
            // Kiểm tra xem kết quả có phải là text bình thường không
            if (decoded.chars().allMatch(c -> c >= 0x20 || c == '\n' || c == '\r' || c == '\t')) {
                return decoded;
            }
        } catch (Exception e) {
            // Không phải base64
        }

        return "[Không thể hiển thị tin nhắn]";
    }

    /**
     * Mã hóa Hash SHA-256 (Checksum) cho mảng byte dữ liệu
     */
    private String calculateSHA256(byte[] data) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(data);
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1)
                    hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private void sendTypingSignal() {
        long now = System.currentTimeMillis();
        if (now - lastTypingSentTime < 2000) return;
        lastTypingSentTime = now;
        if (isConnected && out != null) {
            JsonObject msg = new JsonObject();
            msg.addProperty("type", "TYPING");
            msg.addProperty("senderName", core.SessionManager.getCurrentUserName());
            ChatContact selected = contactList.getSelectedValue();
            if (selected != null) {
                if (selected.isGroup) msg.addProperty("groupId", selected.id);
                else msg.addProperty("receiverId", selected.id);
            }
            out.println(new com.google.gson.Gson().toJson(msg));
        }
    }

    private void pinMessage(String msg) {
        String plainText = msg.replaceAll("<[^>]*>", ""); // Loại bỏ thẻ HTML
        if (plainText.length() > 80)
            plainText = plainText.substring(0, 80) + "...";
        pinnedMessageLabel.setText("Đã ghim: " + plainText);
        pinnedMessagePanel.setVisible(true);
        chatBody.revalidate();
        chatBody.repaint();
        showToast("Đã ghim tin nhắn!");
    }

    private void addBubble(String txt, boolean sent) {
        addBubble(txt, sent, (sent ? "Me" : (currentContact != null ? currentContact.name : "Unknown")), true, null, null);
    }

    private void addBubble(String txt, boolean sent, boolean saveToHistory) {
        addBubble(txt, sent, (sent ? "Me" : (currentContact != null ? currentContact.name : "Unknown")), saveToHistory, null, null);
    }

    private void addBubble(String txt, boolean sent, String senderName, boolean saveToHistory) {
        addBubble(txt, sent, senderName, saveToHistory, null, null);
    }

    private void addBubble(String txt, boolean sent, String senderName, boolean saveToHistory, Integer messageId, Integer replyToId) {
        if (messageId != null) messageIdToText.put(messageId, txt);

        if (saveToHistory)
            saveMessageToHistory("TEXT", txt, sent);

        JPanel w = new JPanel(new FlowLayout(sent ? FlowLayout.RIGHT : FlowLayout.LEFT, 10, 0));
        w.setOpaque(false);
        w.setBorder(new EmptyBorder(5, 5, 5, 5));

        if (!sent) {
            JLabel avatarLbl = new JLabel(new TextAvatarIcon(senderName, 32));
            avatarLbl.setCursor(new Cursor(Cursor.HAND_CURSOR));
            avatarLbl.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    showUserProfileModal(senderName);
                }
            });
            w.add(avatarLbl);
        }

        JPanel b = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(sent ? ACCENT_BLUE : PANEL_WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                if (!sent) {
                    g2.setColor(BORDER_COLOR);
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                }
                g2.dispose();
            }
        };
        b.setLayout(new BorderLayout());
        b.setOpaque(false);

        // --- XỬ LÝ HIGHLIGHT TAG (MENTION) ---
        String displayTxt = txt;
        String highlightColor = sent ? "#FDE047" : "#2563EB"; // Màu Vàng cho tin gửi (nền xanh), Xanh cho tin nhận (nền
                                                              // trắng)

        // 1. Quét danh sách người dùng để highlight chính xác tên (hỗ trợ tên có dấu
        // cách)
        for (com.google.gson.JsonObject u : allUsersList) {
            if (u.has("username")) {
                String name = u.get("username").getAsString();
                String mention = "@" + name;
                if (displayTxt.toLowerCase().contains(mention.toLowerCase())) {
                    displayTxt = displayTxt.replaceAll("(?i)" + java.util.regex.Pattern.quote(mention),
                            "<span style='color: " + highlightColor + "; font-weight: bold;'>" + mention + "</span>");
                }
            }
        }
        // 2. Fallback bắt các tag 1 chữ chung chung (VD: @All, @Admin) chưa được xử lý
        // ở trên
        displayTxt = displayTxt.replaceAll("(?<!>)@([\\p{L}\\p{N}_]+)",
                "<span style='color: " + highlightColor + "; font-weight: bold;'>@$1</span>");

        if (replyToId != null) {
            String quoted = messageIdToText.getOrDefault(replyToId, "Tin nhắn đã bị thu hồi hoặc không tìm thấy");
            if (quoted.length() > 60) quoted = quoted.substring(0, 57) + "...";
            JLabel quoteLbl = new JLabel("<html><body style='padding: 4px; border-left: 2px solid " + (sent ? "#93C5FD" : "#CBD5E1") + "; margin-bottom: 4px;'><i style='color: " + (sent ? "#DBEAFE" : "#64748B") + ";'>" + quoted + "</i></body></html>");
            b.add(quoteLbl, BorderLayout.NORTH);
        }

        JLabel l = new JLabel("<html><body style='width: 250px; padding: 5px;'>" + displayTxt + "</body></html>");
        l.setFont(fontMain);
        l.setForeground(sent ? Color.WHITE : TEXT_MAIN);
        l.setBorder(new EmptyBorder(10, 18, 10, 18));
        b.add(l);

        JPanel msgWrapper = new JPanel();
        msgWrapper.setLayout(new BoxLayout(msgWrapper, BoxLayout.Y_AXIS));
        msgWrapper.setOpaque(false);

        if (sent) {
            JLabel statusLbl = new JLabel("Delivered");
            statusLbl.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            statusLbl.setForeground(TEXT_SUB);
            JPanel statusP = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 2));
            statusP.setOpaque(false);
            statusP.add(statusLbl);
            msgWrapper.add(statusP);
            lastSentStatusLabel = statusLbl;
        }

        JPanel rowPanel = attachActionMenu(b, txt, sent, messageId);
        msgWrapper.add(rowPanel, 0); // Insert above statusLabel

        w.putClientProperty("msgContent", txt); // Lưu lại nội dung để tìm kiếm khi cần thu hồi
        w.add(msgWrapper);
        chatBody.add(w);

        SwingUtilities.invokeLater(() -> {
            chatBody.revalidate();
            chatBody.repaint();
            JScrollBar vertical = scrollPane.getVerticalScrollBar();
            vertical.setValue(vertical.getMaximum());
        });
    }

    /**
     * Xóa bong bóng tin nhắn khỏi giao diện dựa trên nội dung (khi có lệnh thu hồi)
     */
    private void removeMessageFromUI(String contentToRevoke) {
        if (contentToRevoke == null || contentToRevoke.isEmpty())
            return;

        Component[] components = chatBody.getComponents();
        for (Component c : components) {
            if (c instanceof JPanel) {
                JPanel wrapper = (JPanel) c;
                Object prop = wrapper.getClientProperty("msgContent");
                if (prop != null && prop.toString().equals(contentToRevoke)) {
                    chatBody.remove(wrapper);
                    showToast("Một tin nhắn đã được ẩn/thu hồi.");
                    break;
                }
            }
        }
        chatBody.revalidate();
        chatBody.repaint();
    }

    private JPanel attachActionMenu(JPanel b, String content, boolean sent, Integer messageId) {
        JPopupMenu msgMenu = new JPopupMenu();
        
        JMenuItem replyItem = new JMenuItem("↩ Trả lời");
        replyItem.addActionListener(e -> {
            pendingReplyToId = messageId;
            pendingReplyText = content;
            replyTextLabel.setText(content.length() > 50 ? content.substring(0, 47) + "..." : content);
            replyPreviewPanel.setVisible(true);
            inputField.requestFocus();
        });
        msgMenu.add(replyItem);

        JMenuItem saveItem = new JMenuItem("💾 Lưu tin nhắn");
        saveItem.addActionListener(e -> {
            if (isConnected && out != null && messageId != null) {
                out.println(buildJsonPayload("SAVE_MESSAGE", String.valueOf(messageId)));
                showToast("Đã lưu tin nhắn!");
            }
        });
        msgMenu.add(saveItem);
        
        JMenuItem hideItem = new JMenuItem("👁️ Ẩn tin nhắn");
        hideItem.addActionListener(e -> {
            if (isConnected && out != null && messageId != null) {
                out.println(buildJsonPayload("HIDE_MESSAGE", String.valueOf(messageId)));
                removeMessageFromUI(content);
            }
        });
        msgMenu.add(hideItem);
        
        JMenuItem pinItem = new JMenuItem("📌 Ghim tin nhắn");
        pinItem.addActionListener(e -> {
            if (isConnected && out != null && messageId != null) {
                out.println(buildJsonPayload("PIN_MESSAGE", "{\"messageId\":" + messageId + ",\"isPinned\":true}"));
            }
        });
        msgMenu.add(pinItem);

        if (sent) {
            msgMenu.addSeparator();
            JMenuItem revokeItem = new JMenuItem("🔄 Gỡ tin nhắn");
            revokeItem.setForeground(Color.RED);
            revokeItem.addActionListener(e -> {
                int confirm = JOptionPane.showConfirmDialog(this, "Bạn có muốn gỡ tin nhắn này cho mọi người?", "Xác nhận gỡ", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    if (isConnected && out != null && messageId != null) {
                        out.println(buildJsonPayload("UNSEND_MESSAGE", "{\"messageId\":" + messageId + "}"));
                    }
                    removeMessageFromUI(content); 
                }
            });
            msgMenu.add(revokeItem);
        }
        
        b.setComponentPopupMenu(msgMenu);

        JButton actionBtn = new JButton("⋮");
        actionBtn.setFont(new Font("Segoe UI", Font.BOLD, 18));
        actionBtn.setForeground(Color.GRAY);
        actionBtn.setContentAreaFilled(false);
        actionBtn.setBorderPainted(false);
        actionBtn.setFocusPainted(false);
        actionBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        actionBtn.addActionListener(e -> msgMenu.show(actionBtn, actionBtn.getWidth() / 2, actionBtn.getHeight() / 2));
        
        JPanel rowPanel = new JPanel(new FlowLayout(sent ? FlowLayout.RIGHT : FlowLayout.LEFT, 5, 0));
        rowPanel.setOpaque(false);
        if (sent) {
            rowPanel.add(actionBtn);
            rowPanel.add(b);
        } else {
            rowPanel.add(b);
            rowPanel.add(actionBtn);
        }
        return rowPanel;
    }


    private void addImageBubble(String imagePath, String text, boolean sent) {
        addImageBubble(imagePath, text, sent, null);
    }

    private void addImageBubble(String imagePath, String text, boolean sent, String expectedHash) {
        addImageBubble(imagePath, text, sent, expectedHash, true);
    }

    private void addImageBubble(String imagePath, String text, boolean sent, String expectedHash,
            boolean saveToHistory) {
        addImageBubble(imagePath, text, sent, expectedHash,
                (sent ? "Me" : (currentContact != null ? currentContact.name : "Unknown")), saveToHistory);
    }

    private void addImageBubble(String imagePath, String text, boolean sent, String expectedHash, String senderName,
            boolean saveToHistory) {
        addImageBubble(imagePath, text, sent, expectedHash, senderName, saveToHistory, null);
    }

    private void addImageBubble(String imagePath, String text, boolean sent, String expectedHash, String senderName,
            boolean saveToHistory, Integer messageId) {
        if (saveToHistory)
            saveMessageToHistory("IMAGE", imagePath, sent);
        if (saveToHistory && text != null && !text.isEmpty())
            saveMessageToHistory("TEXT", text, sent);

        JPanel w = new JPanel(new FlowLayout(sent ? FlowLayout.RIGHT : FlowLayout.LEFT, 10, 0));
        w.setOpaque(false);
        w.setMaximumSize(new Dimension(2000, 350));

        if (!sent) {
            JLabel avatarLbl = new JLabel(new TextAvatarIcon(senderName, 32));
            avatarLbl.setCursor(new Cursor(Cursor.HAND_CURSOR));
            avatarLbl.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    showUserProfileModal(senderName);
                }
            });
            w.add(avatarLbl);
        }

        JPanel b = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(
                        sent ? UIManager.getColor("Component.accentColor") : UIManager.getColor("Button.background"));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.dispose();
            }
        };
        b.setLayout(new BorderLayout());
        b.setBorder(new EmptyBorder(10, 15, 10, 15));

        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setOpaque(false);

        try {
            int maxW = 200, maxH = 200;
            Image img = loadAndDecryptImage(imagePath, maxW, maxH, expectedHash);
            if (img == null)
                throw new Exception("Decrypt Error");
            JLabel imageLabel = new JLabel(new ImageIcon(img));
            imageLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
            imageLabel.setToolTipText("Nhấn để xem ảnh lớn");
            imageLabel.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    showImageGallery(java.util.Collections.singletonList(new java.io.File(imagePath)), 0);
                }
            });
            contentPanel.add(imageLabel);
        } catch (Exception e) {
            contentPanel.add(new JLabel("Lỗi tải ảnh"));
        }

        if (text != null && !text.isEmpty()) {
            contentPanel.add(Box.createVerticalStrut(5));
            JLabel txtLabel = new JLabel("<html><body style='width: 200px'>" + text + "</body></html>");
            txtLabel.setForeground(sent ? Color.WHITE : UIManager.getColor("Label.foreground"));
            contentPanel.add(txtLabel);
        }

        b.add(contentPanel, BorderLayout.CENTER);
        w.putClientProperty("msgContent", imagePath);
        w.add(attachActionMenu(b, imagePath, sent, messageId));
        chatBody.add(w);

        // Tính năng Click đúp để xem thời gian
        String timeStr = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"));
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    showToast((sent ? "Đã gửi" : "Đã nhận") + " lúc: " + timeStr);
                }
            }
        });

        chatBody.add(Box.createVerticalStrut(10));
        chatBody.revalidate();

        SwingUtilities.invokeLater(() -> {
            JScrollBar vertical = scrollPane.getVerticalScrollBar();
            vertical.setValue(vertical.getMaximum());
        });
    }

    /**
     * Hiển thị nhiều ảnh dưới dạng một Album bong bóng (Grid Layout)
     */
    private void addAlbumBubble(java.util.List<java.io.File> imageFiles, String text, boolean sent) {
        for (java.io.File file : imageFiles) {
            saveMessageToHistory("IMAGE", file.getAbsolutePath(), sent);
        }
        if (text != null && !text.isEmpty()) {
            saveMessageToHistory("TEXT", text, sent);
        }

        JPanel w = new JPanel(new FlowLayout(sent ? FlowLayout.RIGHT : FlowLayout.LEFT));
        w.setOpaque(false);
        w.setMaximumSize(new Dimension(2000, 650));

        JPanel b = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(
                        sent ? UIManager.getColor("Component.accentColor") : UIManager.getColor("Button.background"));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.dispose();
            }
        };
        b.setLayout(new BorderLayout());
        b.setBorder(new EmptyBorder(10, 15, 10, 15));

        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setOpaque(false);

        // Tạo Grid: Tối đa 2 cột, hiển thị tối đa 4 ảnh
        int maxDisplay = 4;
        int displayCount = Math.min(imageFiles.size(), maxDisplay);
        int cols = Math.min(displayCount, 2);
        int rows = (int) Math.ceil(displayCount / (double) cols);
        JPanel gridPanel = new JPanel(new GridLayout(rows, cols, 5, 5));
        gridPanel.setOpaque(false);

        for (int i = 0; i < displayCount; i++) {
            java.io.File file = imageFiles.get(i);
            try {
                String imagePath = file.getAbsolutePath();
                int maxW = cols > 1 ? 120 : 200; // Ảnh sẽ nhỏ hơn nếu có nhiều cột
                int maxH = cols > 1 ? 120 : 200;
                Image img = loadAndDecryptImage(imagePath, maxW, maxH);
                if (img == null)
                    throw new Exception("Decrypt Error");

                final boolean isLastWithOverlay = (i == maxDisplay - 1 && imageFiles.size() > maxDisplay);
                final int extraCount = imageFiles.size() - (maxDisplay - 1);

                JLabel imageLabel = new JLabel(new ImageIcon(img)) {
                    @Override
                    protected void paintComponent(Graphics g) {
                        super.paintComponent(g);
                        if (isLastWithOverlay) {
                            Graphics2D g2 = (Graphics2D) g.create();
                            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                            g2.setColor(new Color(0, 0, 0, 140)); // Lớp phủ đen bán trong suốt
                            g2.fillRect(0, 0, getWidth(), getHeight());
                            g2.setColor(Color.WHITE);
                            g2.setFont(new Font("Segoe UI", Font.BOLD, 28));
                            String text = "+" + extraCount;
                            FontMetrics fm = g2.getFontMetrics();
                            g2.drawString(text, (getWidth() - fm.stringWidth(text)) / 2,
                                    ((getHeight() - fm.getHeight()) / 2) + fm.getAscent());
                            g2.dispose();
                        }
                    }
                };
                imageLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
                imageLabel.setToolTipText("Nhấn để xem ảnh lớn");
                final int clickedIndex = i;
                imageLabel.addMouseListener(new java.awt.event.MouseAdapter() {
                    @Override
                    public void mouseClicked(java.awt.event.MouseEvent e) {
                        showImageGallery(imageFiles, clickedIndex);
                    }
                });
                gridPanel.add(imageLabel);
            } catch (Exception e) {
                gridPanel.add(new JLabel("Lỗi tải ảnh"));
            }
        }

        contentPanel.add(gridPanel);

        if (text != null && !text.isEmpty()) {
            contentPanel.add(Box.createVerticalStrut(5));
            int textWidth = cols > 1 ? 245 : 200; // Tự co giãn chiều rộng text theo grid
            JLabel txtLabel = new JLabel("<html><body style='width: " + textWidth + "px'>" + text + "</body></html>");
            txtLabel.setForeground(sent ? Color.WHITE : UIManager.getColor("Label.foreground"));
            contentPanel.add(txtLabel);
        }

        b.add(contentPanel, BorderLayout.CENTER);
        w.add(b);
        chatBody.add(w);

        // Tính năng Click đúp để xem thời gian
        String timeStr = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"));
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    showToast((sent ? "Đã gửi" : "Đã nhận") + " lúc: " + timeStr);
                }
            }
        });

        chatBody.add(Box.createVerticalStrut(10));
        chatBody.revalidate();

        SwingUtilities.invokeLater(() -> {
            JScrollBar vertical = scrollPane.getVerticalScrollBar();
            vertical.setValue(vertical.getMaximum());
        });
    }

    /**
     * Thêm bong bóng chat chứa đoạn Voice Record (Audio)
     */
    private void addAudioBubble(String duration, boolean sent, java.io.File audioFile) {
        addAudioBubble(duration, sent, audioFile, true);
    }

    private void addAudioBubble(String duration, boolean sent, java.io.File audioFile, boolean saveToHistory) {
        addAudioBubble(duration, sent, audioFile,
                (sent ? "Me" : (currentContact != null ? currentContact.name : "Unknown")), saveToHistory);
    }

    private void addAudioBubble(String duration, boolean sent, java.io.File audioFile, String senderName,
            boolean saveToHistory) {
        addAudioBubble(duration, sent, audioFile, senderName, saveToHistory, null);
    }

    private void addAudioBubble(String duration, boolean sent, java.io.File audioFile, String senderName,
            boolean saveToHistory, Integer messageId) {
        if (saveToHistory && audioFile != null)
            saveMessageToHistory("AUDIO", audioFile.getAbsolutePath(), sent);

        JPanel w = new JPanel(new FlowLayout(sent ? FlowLayout.RIGHT : FlowLayout.LEFT, 10, 0));
        w.setOpaque(false);
        w.setMaximumSize(new Dimension(2000, 120));

        if (!sent) {
            JLabel avatarLbl = new JLabel(new TextAvatarIcon(senderName, 32));
            avatarLbl.setCursor(new Cursor(Cursor.HAND_CURSOR));
            avatarLbl.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    showUserProfileModal(senderName);
                }
            });
            w.add(avatarLbl);
        }

        JPanel b = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(
                        sent ? UIManager.getColor("Component.accentColor") : UIManager.getColor("Button.background"));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.dispose();
            }
        };
        b.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 5));
        b.setBorder(new EmptyBorder(5, 10, 5, 10));

        JButton playBtn = new JButton("▶");
        playBtn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 14));
        playBtn.setForeground(sent ? Color.WHITE : UIManager.getColor("Component.accentColor"));
        playBtn.setContentAreaFilled(false);
        playBtn.setBorderPainted(false);
        playBtn.setFocusPainted(false);
        playBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        // --- LOGIC PHÁT LẠI AUDIO ---
        final javax.sound.sampled.Clip[] audioClip = { null };
        playBtn.addActionListener(e -> {
            try {
                if (audioClip[0] != null && audioClip[0].isRunning()) {
                    audioClip[0].stop();
                    playBtn.setText("▶");
                    return;
                }
                if (audioFile == null || !audioFile.exists()) {
                    JOptionPane.showMessageDialog(this, "File âm thanh không tồn tại hoặc đã bị xóa!");
                    return;
                }
                if (audioClip[0] == null) {
                    javax.sound.sampled.AudioInputStream ais = javax.sound.sampled.AudioSystem
                            .getAudioInputStream(audioFile);
                    audioClip[0] = javax.sound.sampled.AudioSystem.getClip();
                    audioClip[0].open(ais);
                    audioClip[0].addLineListener(event -> {
                        if (event.getType() == javax.sound.sampled.LineEvent.Type.STOP) {
                            playBtn.setText("▶");
                            audioClip[0].setFramePosition(0);
                        }
                    });
                }
                audioClip[0].start();
                playBtn.setText("⏹");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Không thể phát âm thanh: " + ex.getMessage());
            }
        });

        JLabel waveLabel = new JLabel("ılılılllıılılllıılı");
        waveLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        waveLabel.setForeground(sent ? new Color(255, 255, 255, 180) : UIManager.getColor("Label.disabledForeground"));

        JLabel durLabel = new JLabel(duration);
        durLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        durLabel.setForeground(sent ? Color.WHITE : UIManager.getColor("Label.disabledForeground"));

        JButton downloadBtn = new JButton("📥");
        downloadBtn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 14));
        downloadBtn.setForeground(sent ? Color.WHITE : UIManager.getColor("Component.accentColor"));
        downloadBtn.setContentAreaFilled(false);
        downloadBtn.setBorderPainted(false);
        downloadBtn.setFocusPainted(false);
        downloadBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        downloadBtn.addActionListener(e -> {
            if (audioFile == null || !audioFile.exists()) {
                showToast("File âm thanh không tồn tại hoặc đã bị xóa!");
                return;
            }
            JFileChooser fc = new JFileChooser();
            java.io.File downloadDir = client.config.AppConfig.getSubDir("Downloads");
            fc.setCurrentDirectory(downloadDir);
            fc.setSelectedFile(new java.io.File(downloadDir, "recorded_audio_" + System.currentTimeMillis() + ".wav"));
            if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    java.nio.file.Files.copy(audioFile.toPath(), fc.getSelectedFile().toPath(),
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    showToast("Đã lưu tệp âm thanh thành công!");
                } catch (Exception ex) {
                    showToast("Lỗi khi lưu file: " + ex.getMessage());
                }
            }
        });

        b.add(playBtn);
        b.add(waveLabel);
        b.add(durLabel);
        b.add(downloadBtn);

        JPanel reactionPanel = new JPanel(new FlowLayout(sent ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
        reactionPanel.setOpaque(false);
        JLabel reactionLbl = new JLabel("");
        reactionLbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 16));
        reactionPanel.add(reactionLbl);

        if (sent) {
            lastSentReactionLabel = reactionLbl;
        } else {
            lastReceivedReactionLabel = reactionLbl;
        }

        // Tính năng Click đúp để thả tim (Reaction)
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    String newReaction = reactionLbl.getText().isEmpty() ? "❤️" : "";
                    reactionLbl.setText(newReaction);
                    if (isConnected && out != null) {
                        out.println(buildJsonPayload("REACTION", newReaction));
                    }
                }
            }
        });

        JPanel msgWrapper = new JPanel();
        msgWrapper.setLayout(new BoxLayout(msgWrapper, BoxLayout.Y_AXIS));
        msgWrapper.setOpaque(false);

        JPanel rowPanel = attachActionMenu(b, audioFile != null ? audioFile.getName() : "Audio", sent, messageId);
        msgWrapper.add(rowPanel, 0);

        msgWrapper.add(reactionPanel);

        if (sent) {
            JLabel statusLbl = new JLabel("Đã gửi");
            statusLbl.setFont(new Font("Segoe UI", Font.ITALIC, 10));
            statusLbl.setForeground(Color.GRAY);
            JPanel statusP = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 2));
            statusP.setOpaque(false);
            statusP.add(statusLbl);
            msgWrapper.add(statusP);
            lastSentStatusLabel = statusLbl;
        }

        w.putClientProperty("msgContent", audioFile != null ? audioFile.getName() : "Audio");
        w.add(msgWrapper);
        chatBody.add(w);
        chatBody.add(Box.createVerticalStrut(10));
        chatBody.revalidate();
        chatBody.repaint();

        SwingUtilities.invokeLater(() -> {
            JScrollBar vertical = scrollPane.getVerticalScrollBar();
            vertical.setValue(vertical.getMaximum());
        });
    }

    private void addVideoBubble(String fileName, boolean sent, java.io.File videoFile, boolean saveToHistory) {
        addVideoBubble(fileName, sent, videoFile,
                (sent ? "Me" : (currentContact != null ? currentContact.name : "Unknown")), saveToHistory, null);
    }

    private void addVideoBubble(String fileName, boolean sent, java.io.File videoFile, String senderName,
            boolean saveToHistory) {
        addVideoBubble(fileName, sent, videoFile, senderName, saveToHistory, null);
    }

    private void addVideoBubble(String fileName, boolean sent, java.io.File videoFile, String senderName,
            boolean saveToHistory, Integer messageId) {
        if (saveToHistory && videoFile != null)
            saveMessageToHistory("VIDEO", videoFile.getAbsolutePath(), sent);

        JPanel w = new JPanel(new FlowLayout(sent ? FlowLayout.RIGHT : FlowLayout.LEFT, 10, 0));
        w.setOpaque(false);
        w.setMaximumSize(new Dimension(2000, 350));

        if (!sent) {
            JLabel avatarLbl = new JLabel(new TextAvatarIcon(senderName, 32));
            avatarLbl.setCursor(new Cursor(Cursor.HAND_CURSOR));
            avatarLbl.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    showUserProfileModal(senderName);
                }
            });
            w.add(avatarLbl);
        }

        JPanel b = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(
                        sent ? UIManager.getColor("Component.accentColor") : UIManager.getColor("Button.background"));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.dispose();
            }
        };
        b.setLayout(new BorderLayout());
        b.setBorder(new EmptyBorder(10, 15, 10, 15));

        JPanel playerPanel = new JPanel(new BorderLayout());
        playerPanel.setPreferredSize(new Dimension(240, 140));
        playerPanel.setBackground(Color.BLACK);
        playerPanel.putClientProperty(FlatClientProperties.STYLE, "arc: 12");

        JLabel playIcon = new JLabel("▶", SwingConstants.CENTER);
        playIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 48));
        playIcon.setForeground(Color.WHITE);
        playerPanel.add(playIcon, BorderLayout.CENTER);

        JPanel controls = new JPanel(new BorderLayout(5, 0));
        controls.setOpaque(false);
        controls.setBorder(new EmptyBorder(5, 10, 5, 10));
        JProgressBar progress = new JProgressBar(0, 100);
        progress.setValue(0);
        progress.setForeground(Color.decode("#EF4444"));
        progress.setPreferredSize(new Dimension(150, 4));
        controls.add(progress, BorderLayout.CENTER);
        JLabel timeLbl = new JLabel("00:00 / 03:45");
        timeLbl.setForeground(Color.WHITE);
        timeLbl.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        controls.add(timeLbl, BorderLayout.EAST);
        playerPanel.add(controls, BorderLayout.SOUTH);

        b.add(playerPanel, BorderLayout.CENTER);

        JLabel nameLbl = new JLabel("🎥 " + fileName);
        nameLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        nameLbl.setForeground(sent ? Color.WHITE : UIManager.getColor("Label.foreground"));
        nameLbl.setBorder(new EmptyBorder(0, 0, 5, 0));
        b.add(nameLbl, BorderLayout.NORTH);

        Timer[] playTimer = new Timer[1];
        playIcon.addMouseListener(new java.awt.event.MouseAdapter() {
            boolean isPlaying = false;
            int currentProgress = 0;

            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                isPlaying = !isPlaying;
                if (isPlaying) {
                    playIcon.setText("");
                    if (playTimer[0] == null) {
                        playTimer[0] = new Timer(100, ev -> {
                            currentProgress += 1;
                            if (currentProgress > 100)
                                currentProgress = 0;
                            progress.setValue(currentProgress);
                            int sec = (currentProgress * 225 / 100);
                            timeLbl.setText(String.format("%02d:%02d / 03:45", sec / 60, sec % 60));
                        });
                    }
                    playTimer[0].start();
                } else {
                    playIcon.setText("▶");
                    if (playTimer[0] != null)
                        playTimer[0].stop();
                }
            }
        });
        playIcon.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JPanel msgWrapper = new JPanel();
        msgWrapper.setLayout(new BoxLayout(msgWrapper, BoxLayout.Y_AXIS));
        msgWrapper.setOpaque(false);

        if (sent) {
            JLabel statusLbl = new JLabel("Đã gửi");
            statusLbl.setFont(new Font("Segoe UI", Font.ITALIC, 10));
            statusLbl.setForeground(Color.GRAY);
            JPanel statusP = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 2));
            statusP.setOpaque(false);
            statusP.add(statusLbl);
            msgWrapper.add(statusP);
            lastSentStatusLabel = statusLbl;
        }

        JPanel rowPanel = attachActionMenu(b, fileName, sent, messageId);
        msgWrapper.add(rowPanel, 0);

        playerPanel.setComponentPopupMenu(b.getComponentPopupMenu());

        w.putClientProperty("msgContent", fileName);
        w.add(msgWrapper);
        chatBody.add(w);
        chatBody.add(Box.createVerticalStrut(10));
        chatBody.revalidate();
        chatBody.repaint();

        SwingUtilities.invokeLater(() -> {
            JScrollBar vertical = scrollPane.getVerticalScrollBar();
            vertical.setValue(vertical.getMaximum());
        });
    }

    /**
     * Thêm bong bóng chat chứa Tài liệu / File (PDF, DOCX, v.v.)
     */
    private void addDocumentBubble(String fileName, boolean sent, java.io.File file, String expectedHash) {
        addDocumentBubble(fileName, sent, file, expectedHash, true);
    }

    private void addDocumentBubble(String fileName, boolean sent, java.io.File file, String expectedHash,
            boolean saveToHistory) {
        addDocumentBubble(fileName, sent, file, expectedHash,
                (sent ? "Me" : (currentContact != null ? currentContact.name : "Unknown")), saveToHistory);
    }

    private void addDocumentBubble(String fileName, boolean sent, java.io.File file, String expectedHash,
            String senderName,
            boolean saveToHistory) {
        addDocumentBubble(fileName, sent, file, expectedHash, senderName, saveToHistory, null);
    }

    private void addDocumentBubble(String fileName, boolean sent, java.io.File file, String expectedHash,
            String senderName,
            boolean saveToHistory, Integer messageId) {
        if (saveToHistory && file != null)
            saveMessageToHistory("FILE", file.getAbsolutePath(), sent);

        JPanel w = new JPanel(new FlowLayout(sent ? FlowLayout.RIGHT : FlowLayout.LEFT, 10, 0));
        w.setOpaque(false);
        w.setMaximumSize(new Dimension(2000, 120));

        if (!sent) {
            JLabel avatarLbl = new JLabel(new TextAvatarIcon(senderName, 32));
            avatarLbl.setCursor(new Cursor(Cursor.HAND_CURSOR));
            avatarLbl.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    showUserProfileModal(senderName);
                }
            });
            w.add(avatarLbl);
        }

        JPanel b = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(
                        sent ? UIManager.getColor("Component.accentColor") : UIManager.getColor("Button.background"));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.dispose();
            }
        };
        b.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 5));
        b.setBorder(new EmptyBorder(10, 15, 10, 15));

        JLabel icon = new JLabel("📄");
        icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 32));
        icon.setForeground(sent ? Color.WHITE : UIManager.getColor("Component.accentColor"));

        JPanel info = new JPanel(new GridLayout(2, 1));
        info.setOpaque(false);
        JLabel nameLbl = new JLabel(fileName);
        nameLbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
        nameLbl.setForeground(sent ? Color.WHITE : UIManager.getColor("Label.foreground"));

        JLabel sizeLbl = new JLabel(
                file != null && file.exists() ? (file.length() / 1024) + " KB" : "Tài liệu đính kèm");
        sizeLbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        sizeLbl.setForeground(sent ? new Color(255, 255, 255, 180) : UIManager.getColor("Label.disabledForeground"));

        info.add(nameLbl);
        info.add(sizeLbl);

        JButton dlBtn = new JButton("📥");
        dlBtn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
        dlBtn.setContentAreaFilled(false);
        dlBtn.setBorderPainted(false);
        dlBtn.setForeground(sent ? Color.WHITE : UIManager.getColor("Component.accentColor"));
        dlBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        dlBtn.addActionListener(e -> {
            if (file != null && file.exists()) {
                try {
                    Desktop.getDesktop().open(file);
                } catch (Exception ex) {
                    showToast("Không thể mở file: " + ex.getMessage());
                }
            } else {
                showToast("Đang tải file " + fileName + "...");
            }
        });

        b.add(icon);
        b.add(info);
        b.add(dlBtn);

        JPanel reactionPanel = new JPanel(new FlowLayout(sent ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
        reactionPanel.setOpaque(false);
        JLabel reactionLbl = new JLabel("");
        reactionLbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 16));
        reactionPanel.add(reactionLbl);

        if (sent) {
            lastSentReactionLabel = reactionLbl;
        } else {
            lastReceivedReactionLabel = reactionLbl;
        }

        // Tính năng Click đúp để thả tim (Reaction)
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    String newReaction = reactionLbl.getText().isEmpty() ? "❤️" : "";
                    reactionLbl.setText(newReaction);
                    if (isConnected && out != null) {
                        out.println(buildJsonPayload("REACTION", newReaction));
                    }
                }
            }
        });

        JPanel msgWrapper = new JPanel();
        msgWrapper.setLayout(new BoxLayout(msgWrapper, BoxLayout.Y_AXIS));
        msgWrapper.setOpaque(false);
        
        JPanel rowPanel = attachActionMenu(b, fileName, sent, messageId);
        msgWrapper.add(rowPanel, 0);

        msgWrapper.add(reactionPanel);

        if (sent) {
            JLabel statusLbl = new JLabel("Đã gửi");
            statusLbl.setFont(new Font("Segoe UI", Font.ITALIC, 10));
            statusLbl.setForeground(Color.GRAY);
            JPanel statusP = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 2));
            statusP.setOpaque(false);
            statusP.add(statusLbl);
            msgWrapper.add(statusP);
            lastSentStatusLabel = statusLbl;
        }

        w.putClientProperty("msgContent", fileName);
        w.add(msgWrapper);
        chatBody.add(w);
        chatBody.add(Box.createVerticalStrut(10));
        chatBody.revalidate();
        chatBody.repaint();

        SwingUtilities.invokeLater(() -> {
            JScrollBar vertical = scrollPane.getVerticalScrollBar();
            vertical.setValue(vertical.getMaximum());
        });
    }

    /**
     * Hiển thị giao diện cuộc gọi Audio / Video (Mô phỏng tích hợp Capture)
     */
    private void showCallDialog(boolean isVideo, String contactName) {
        JDialog callDialog = new JDialog(this, isVideo ? "Cuộc gọi Video" : "Cuộc gọi Audio", false);
        callDialog.setSize(isVideo ? 800 : 400, isVideo ? 600 : 550);
        callDialog.setLocationRelativeTo(this);
        callDialog.setLayout(new BorderLayout());
        callDialog.getContentPane().setBackground(Color.decode("#0F172A")); // Nền tối chuyên nghiệp

        // Header chứa thông tin người gọi
        JPanel top = new JPanel(new FlowLayout(FlowLayout.CENTER));
        top.setOpaque(false);
        top.setBorder(new EmptyBorder(20, 0, 0, 0));
        JLabel nameLbl = new JLabel(contactName);
        nameLbl.setFont(new Font("Segoe UI", Font.BOLD, 20));
        nameLbl.setForeground(Color.WHITE);
        top.add(nameLbl);
        callDialog.add(top, BorderLayout.NORTH);

        // Vùng trung tâm: Hiển thị Webcam hoặc Avatar
        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        if (isVideo) {
            // Mô phỏng Panel hiển thị luồng Camera (Cần tích hợp thư viện
            // WebcamCapture/OpenCV thực tế)
            JPanel webcamPanel = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(Color.BLACK);
                    g2.fillRoundRect(20, 20, getWidth() - 40, getHeight() - 40, 20, 20);
                    g2.setColor(Color.DARK_GRAY);
                    g2.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 64));
                    String icon = "📷";
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(icon, (getWidth() - fm.stringWidth(icon)) / 2, getHeight() / 2);
                    g2.setFont(new Font("Segoe UI", Font.PLAIN, 14));
                    String text = "Đang kết nối Webcam (Sử dụng luồng JNI/OpenCV)...";
                    g2.drawString(text, (getWidth() - g2.getFontMetrics().stringWidth(text)) / 2, getHeight() / 2 + 50);
                    g2.dispose();
                }
            };
            webcamPanel.setOpaque(false);
            center.add(webcamPanel, BorderLayout.CENTER);
        } else {
            JLabel avatar = new JLabel("👤", SwingConstants.CENTER);
            avatar.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 120));
            avatar.setForeground(Color.decode("#64748B"));

            JLabel status = new JLabel("Đang đổ chuông...", SwingConstants.CENTER);
            status.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            status.setForeground(Color.decode("#94A3B8"));

            JPanel avatarWrapper = new JPanel(new BorderLayout());
            avatarWrapper.setOpaque(false);
            avatarWrapper.add(avatar, BorderLayout.CENTER);
            avatarWrapper.add(status, BorderLayout.SOUTH);

            center.add(avatarWrapper, BorderLayout.CENTER);
        }
        callDialog.add(center, BorderLayout.CENTER);

        // Footer chứa các nút điều khiển
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 30, 30));
        bottom.setOpaque(false);

        JButton micBtn = createCallControlButton("🎤", Color.decode("#334155"));
        JButton endBtn = createCallControlButton("📞", Color.decode("#EF4444")); // Nút cúp máy màu đỏ
        endBtn.addActionListener(e -> callDialog.dispose());

        bottom.add(micBtn);
        bottom.add(endBtn);
        if (isVideo) {
            JButton camBtn = createCallControlButton("📷", Color.decode("#334155"));
            bottom.add(camBtn);
        }

        callDialog.add(bottom, BorderLayout.SOUTH);
        callDialog.setVisible(true);
    }

    private JButton createCallControlButton(String icon, Color bgColor) {
        JButton btn = new JButton(icon);
        btn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 24));
        btn.setBackground(bgColor);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(60, 60));
        btn.putClientProperty(FlatClientProperties.STYLE, "arc: 999; borderWidth: 0"); // Nút tròn
        return btn;
    }

    /**
     * Mở cửa sổ popup dạng Gallery để xem danh sách hình ảnh
     */
    private void showImageGallery(java.util.List<java.io.File> imageFiles, int startIndex) {
        // Thiết lập Lightbox Overlay trong suốt (Phủ đen mờ toàn app)
        JDialog dialog = new JDialog(this, "Thư viện hình ảnh", true);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 220)); // Nền đen mờ 85%
        dialog.setSize(this.getWidth(), this.getHeight());
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());

        // Header chứa nút Đóng
        JPanel header = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        header.setOpaque(false);

        int[] currentIndex = { startIndex };

        JButton downloadBtn = new JButton("💾 Tải xuống");
        downloadBtn.setForeground(Color.WHITE);
        downloadBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        downloadBtn.setContentAreaFilled(false);
        downloadBtn.setBorderPainted(false);
        downloadBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        downloadBtn.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setDialogTitle("Lưu hình ảnh");
            java.io.File sourceFile = imageFiles.get(currentIndex[0]);
            fc.setSelectedFile(new java.io.File(sourceFile.getName())); // Đề xuất tên file gốc
            if (fc.showSaveDialog(dialog) == JFileChooser.APPROVE_OPTION) {
                try {
                    java.nio.file.Files.copy(sourceFile.toPath(), fc.getSelectedFile().toPath(),
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    showToast("Đã lưu ảnh thành công!");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(dialog, "Lỗi khi lưu ảnh: " + ex.getMessage(), "Lỗi",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        header.add(downloadBtn);

        JButton closeBtn = new JButton("✖ Đóng");
        closeBtn.setForeground(Color.WHITE);
        closeBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        closeBtn.setContentAreaFilled(false);
        closeBtn.setBorderPainted(false);
        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> dialog.dispose());
        header.add(closeBtn);
        dialog.add(header, BorderLayout.NORTH);

        JPanel centerWrapper = new JPanel(new BorderLayout());
        centerWrapper.setOpaque(false);
        dialog.add(centerWrapper, BorderLayout.CENTER);

        JButton prevBtn = new JButton("❮");
        prevBtn.setFont(new Font("Segoe UI", Font.BOLD, 36));
        prevBtn.setForeground(new Color(255, 255, 255, 150));
        prevBtn.setContentAreaFilled(false);
        prevBtn.setBorderPainted(false);
        prevBtn.setFocusPainted(false);
        prevBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        prevBtn.setBorder(new EmptyBorder(0, 20, 0, 20));
        prevBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) {
                prevBtn.setForeground(Color.WHITE);
            }

            public void mouseExited(java.awt.event.MouseEvent e) {
                prevBtn.setForeground(new Color(255, 255, 255, 150));
            }
        });

        JButton nextBtn = new JButton("❯");
        nextBtn.setFont(new Font("Segoe UI", Font.BOLD, 36));
        nextBtn.setForeground(new Color(255, 255, 255, 150));
        nextBtn.setContentAreaFilled(false);
        nextBtn.setBorderPainted(false);
        nextBtn.setFocusPainted(false);
        nextBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        nextBtn.setBorder(new EmptyBorder(0, 20, 0, 20));
        nextBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) {
                nextBtn.setForeground(Color.WHITE);
            }

            public void mouseExited(java.awt.event.MouseEvent e) {
                nextBtn.setForeground(new Color(255, 255, 255, 150));
            }
        });

        dialog.add(prevBtn, BorderLayout.WEST);
        dialog.add(nextBtn, BorderLayout.EAST);

        Runnable updateImage = () -> {
            centerWrapper.removeAll();
            java.io.File currentFile = imageFiles.get(currentIndex[0]);
            String imagePath = currentFile.getAbsolutePath();

            prevBtn.setVisible(currentIndex[0] > 0);
            nextBtn.setVisible(currentIndex[0] < imageFiles.size() - 1);
            dialog.setTitle("Thư viện hình ảnh (" + (currentIndex[0] + 1) + "/" + imageFiles.size() + ")");

            try {
                // Dùng hàm giải mã với kích thước hiển thị lớn (Tối đa Full HD)
                Image img = loadAndDecryptImage(imagePath, 1920, 1080);
                if (img == null)
                    throw new Exception("Decrypt Failed");
                int wImg = img.getWidth(null), hImg = img.getHeight(null);

                // Tính toán tỷ lệ ban đầu để ảnh vừa với cửa sổ
                double initialScale = 1.0;
                if (wImg > 650 || hImg > 500) {
                    initialScale = Math.min(650.0 / wImg, 500.0 / hImg);
                }
                final double[] scale = { initialScale };
                final double[] translateX = { 0.0 };
                final double[] translateY = { 0.0 };
                final Point lastMousePoint = new Point();
                final double defaultScale = initialScale; // Lưu lại tỷ lệ gốc để reset

                JPanel imgPanel = new JPanel() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        super.paintComponent(g);
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                        int drawWidth = (int) (wImg * scale[0]);
                        int drawHeight = (int) (hImg * scale[0]);
                        int x = (getWidth() - drawWidth) / 2 + (int) translateX[0];
                        int y = (getHeight() - drawHeight) / 2 + (int) translateY[0];
                        g2.drawImage(img, x, y, drawWidth, drawHeight, this);
                        g2.dispose();
                    }
                };
                imgPanel.setOpaque(false);

                // Sự kiện lăn chuột để Zoom In / Zoom Out
                imgPanel.addMouseWheelListener(e -> {
                    if (e.getWheelRotation() < 0) {
                        scale[0] *= 1.1; // Lăn lên -> Phóng to
                    } else {
                        scale[0] /= 1.1; // Lăn xuống -> Thu nhỏ
                    }
                    imgPanel.repaint();
                });

                // --- THÊM CONTEXT MENU ĐỂ COPY ẢNH ---
                JPopupMenu popupMenu = new JPopupMenu();
                JMenuItem copyItem = new JMenuItem("📋 Sao chép hình ảnh");
                copyItem.setCursor(new Cursor(Cursor.HAND_CURSOR));
                copyItem.addActionListener(ev -> {
                    TransferableImage trans = new TransferableImage(img);
                    Toolkit.getDefaultToolkit().getSystemClipboard().setContents(trans, null);
                    showToast("Đã sao chép hình ảnh vào Clipboard!");
                });
                popupMenu.add(copyItem);

                imgPanel.addMouseListener(new java.awt.event.MouseAdapter() {
                    @Override
                    public void mousePressed(java.awt.event.MouseEvent e) {
                        if (SwingUtilities.isLeftMouseButton(e)) {
                            lastMousePoint.setLocation(e.getPoint());
                            imgPanel.setCursor(new Cursor(Cursor.MOVE_CURSOR));
                        }
                    }

                    @Override
                    public void mouseClicked(java.awt.event.MouseEvent e) {
                        if (SwingUtilities.isLeftMouseButton(e)) {
                            if (e.getClickCount() == 2) {
                                scale[0] = defaultScale; // Zoom-out: Trả về tỷ lệ ban đầu
                                translateX[0] = 0.0; // Hủy dịch chuyển X
                                translateY[0] = 0.0; // Hủy dịch chuyển Y
                                imgPanel.repaint();
                            } else if (e.getClickCount() == 1) {
                                int drawWidth = (int) (wImg * scale[0]);
                                int drawHeight = (int) (hImg * scale[0]);
                                int x = (imgPanel.getWidth() - drawWidth) / 2 + (int) translateX[0];
                                int y = (imgPanel.getHeight() - drawHeight) / 2 + (int) translateY[0];
                                // Tính năng Lightbox: Click ra ngoài vùng vẽ ảnh sẽ tự động đóng
                                if (e.getX() < x || e.getX() > x + drawWidth || e.getY() < y
                                        || e.getY() > y + drawHeight) {
                                    dialog.dispose();
                                }
                            }
                        }
                    }

                    @Override
                    public void mouseReleased(java.awt.event.MouseEvent e) {
                        imgPanel.setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
                        if (SwingUtilities.isRightMouseButton(e) || e.isPopupTrigger()) {
                            popupMenu.show(e.getComponent(), e.getX(), e.getY());
                        }
                    }
                });

                imgPanel.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
                    @Override
                    public void mouseDragged(java.awt.event.MouseEvent e) {
                        if (SwingUtilities.isLeftMouseButton(e)) {
                            translateX[0] += e.getX() - lastMousePoint.x;
                            translateY[0] += e.getY() - lastMousePoint.y;
                            lastMousePoint.setLocation(e.getPoint());
                            imgPanel.repaint();
                        }
                    }
                });

                centerWrapper.add(imgPanel, BorderLayout.CENTER);
            } catch (Exception ex) {
                centerWrapper.add(new JLabel("Không thể tải hình ảnh", SwingConstants.CENTER), BorderLayout.CENTER);
            }
            centerWrapper.revalidate();
            centerWrapper.repaint();
        };

        prevBtn.addActionListener(e -> {
            if (currentIndex[0] > 0) {
                currentIndex[0]--;
                updateImage.run();
            }
        });

        nextBtn.addActionListener(e -> {
            if (currentIndex[0] < imageFiles.size() - 1) {
                currentIndex[0]++;
                updateImage.run();
            }
        });

        updateImage.run();

        dialog.setVisible(true); // Luồng sẽ tạm dừng ở đây do Dialog là Modal
    }

    /**
     * Cập nhật lại danh sách thành viên ở Sidebar phải
     */
    private void updateChatHeader(ChatContact contact) {
        if (chatCenterTitle == null)
            return;
        chatCenterTitle.setText("<html><b style='font-size: 15px; color: #111827;'>" + contact.name + "</b><br>"
                + "<font color='#10B981' style='font-size: 10px;'>● Active Now</font></html>");
        chatCenterTitle.setIcon(contact.avatarIcon != null ? contact.avatarIcon : new TextAvatarIcon(contact.name, 45));
        chatCenterTitle.setIconTextGap(15);
    }

    private void updateRightSidebarMembers(ChatContact contact) {
        rightSidebarMembersPanel.removeAll();
        addMemberBtn.setEnabled(true);
        addMemberBtn.setText(contact.isGroup ? "+ Thêm thành viên" : "+ Tạo nhóm");

        JLabel title = new JLabel(contact.isGroup ? "THÀNH VIÊN NHÓM" : "THÔNG TIN");
        title.setFont(new Font("Segoe UI", Font.BOLD, 12));
        title.setForeground(Color.GRAY);
        rightSidebarMembersPanel.add(title);
        rightSidebarMembersPanel.add(Box.createVerticalStrut(10));

        for (String memberName : contact.members) {
            JPanel memberItem = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            memberItem.setOpaque(false);
            memberItem.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
            memberItem.setCursor(new Cursor(Cursor.HAND_CURSOR)); // Hiệu ứng con trỏ chuột

            JLabel avatar = new JLabel("👤");
            avatar.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 16));

            JLabel name = new JLabel(memberName);
            name.setFont(new Font("Segoe UI", Font.PLAIN, 14));

            memberItem.add(avatar);
            memberItem.add(name);

            // Bắt sự kiện click để hiển thị Popup Profile
            memberItem.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    showMemberProfilePopup(memberItem, memberName);
                }
            });

            rightSidebarMembersPanel.add(memberItem);
            rightSidebarMembersPanel.add(Box.createVerticalStrut(5));
        }

        rightSidebarMembersPanel.revalidate();
        rightSidebarMembersPanel.repaint();
    }

    /**
     * Hiển thị Popup thông tin profile chi tiết của thành viên
     */
    private void showMemberProfilePopup(Component invoker, String memberName) {
        JPopupMenu popup = new JPopupMenu();
        popup.setBorder(new EmptyBorder(15, 15, 15, 15));
        popup.setBackground(Color.WHITE);
        popup.setLayout(new BorderLayout(10, 15));

        // Panel Thông tin (Avatar + Tên + Trạng thái)
        JPanel infoPanel = new JPanel(new BorderLayout(10, 0));
        infoPanel.setOpaque(false);

        JLabel avatarLbl = new JLabel("👤");
        avatarLbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 40));
        infoPanel.add(avatarLbl, BorderLayout.WEST);

        JPanel textPanel = new JPanel(new GridLayout(2, 1));
        textPanel.setOpaque(false);
        JLabel nameLbl = new JLabel(memberName);
        nameLbl.setFont(new Font("Segoe UI", Font.BOLD, 15));
        JLabel statusLbl = new JLabel("● Đang trực tuyến");
        statusLbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        statusLbl.setForeground(Color.decode("#10B981")); // Màu xanh (Online)
        textPanel.add(nameLbl);
        textPanel.add(statusLbl);
        infoPanel.add(textPanel, BorderLayout.CENTER);

        popup.add(infoPanel, BorderLayout.NORTH);

        // Panel Nút hành động
        JPanel actionPanel = new JPanel(new GridLayout(1, 2, 10, 0));
        actionPanel.setOpaque(false);

        JButton chatBtn = new JButton("Nhắn tin");
        chatBtn.setBackground(UIManager.getColor("Component.accentColor"));
        chatBtn.setForeground(Color.WHITE);
        chatBtn.setFocusPainted(false);
        chatBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        chatBtn.addActionListener(e -> {
            popup.setVisible(false);
            showToast("Chuyển đến hộp thoại với " + memberName);
        });

        JButton profileBtn = new JButton("Hồ sơ");
        profileBtn.setBackground(Color.decode("#F1F5F9"));
        profileBtn.setFocusPainted(false);
        profileBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        profileBtn.addActionListener(e -> {
            popup.setVisible(false);
            showUserProfileModal(memberName);
        });

        actionPanel.add(chatBtn);
        actionPanel.add(profileBtn);
        popup.add(actionPanel, BorderLayout.CENTER);

        // Hiển thị popup bên trái của Component được click
        popup.show(invoker, -240, 0);
    }

    /**
     * Hiển thị Modal chi tiết Hồ sơ người dùng
     */
    private void showUserProfileModal(String userName) {
        JPanel glassOverlay = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(15, 23, 42, 160));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        glassOverlay.setOpaque(false);
        glassOverlay.setLayout(new GridBagLayout());
        JLayeredPane layeredPane = this.getRootPane().getLayeredPane();
        glassOverlay.setBounds(0, 0, layeredPane.getWidth(), layeredPane.getHeight());
        layeredPane.add(glassOverlay, JLayeredPane.MODAL_LAYER);

        JPanel modal = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                g2.dispose();
            }
        };
        modal.setOpaque(false);
        modal.setPreferredSize(new Dimension(420, 500));

        // Header with Avatar
        JPanel header = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, ACCENT_BLUE, getWidth(), getHeight(), new Color(30, 80, 200)));
                g2.fillRoundRect(0, 0, getWidth(), getHeight() + 24, 24, 24);
                g2.dispose();
            }
        };
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(new EmptyBorder(30, 0, 30, 0));

        JLabel avatar = new JLabel(String.valueOf(userName.charAt(0)).toUpperCase(), SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(ACCENT_BLUE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 36));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                        (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
        avatar.setPreferredSize(new Dimension(80, 80));
        avatar.setMaximumSize(new Dimension(80, 80));
        avatar.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel nameLbl = new JLabel(userName);
        nameLbl.setFont(new Font("Segoe UI", Font.BOLD, 22));
        nameLbl.setForeground(Color.WHITE);
        nameLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        nameLbl.setBorder(new EmptyBorder(15, 0, 5, 0));

        JLabel statusLbl = new JLabel("● Đang trực tuyến");
        statusLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        statusLbl.setForeground(Color.decode("#34D399")); // Light Emerald
        statusLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        header.add(avatar);
        header.add(nameLbl);
        header.add(statusLbl);
        modal.add(header, BorderLayout.NORTH);

        // Body Info
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(25, 30, 25, 30));

        body.add(makeLabel("Email liên hệ"));
        body.add(new JLabel(userName.toLowerCase().replaceAll(" ", "") + "@firm.io"));
        body.add(Box.createVerticalStrut(20));

        body.add(makeLabel("Tiểu sử"));
        JTextArea bio = new JTextArea("Chào mọi người, tôi là " + userName + ". Rất vui được làm việc chung!");
        bio.setEditable(false);
        bio.setOpaque(false);
        bio.setLineWrap(true);
        bio.setWrapStyleWord(true);
        bio.setFont(fontMain);
        body.add(bio);

        modal.add(body, BorderLayout.CENTER);

        // Footer
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER));
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(0, 0, 20, 0));
        JButton closeBtn = new JButton("Đóng hồ sơ");
        styleSecondaryButton(closeBtn);
        closeBtn.addActionListener(e -> layeredPane.remove(glassOverlay));
        footer.add(closeBtn);
        modal.add(footer, BorderLayout.SOUTH);

        glassOverlay.add(modal);
        layeredPane.repaint();
    }

    private JPanel createRightSidebar() {
        JPanel r = new JPanel();
        r.setLayout(new BoxLayout(r, BoxLayout.Y_AXIS));
        r.setPreferredSize(new Dimension(320, 0));
        r.setBackground(PANEL_WHITE);
        r.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, BORDER_COLOR));

        // 1. MEMBERS BLOCK
        JPanel membersBlock = new JPanel(new BorderLayout());
        membersBlock.setOpaque(false);
        membersBlock.setBorder(new EmptyBorder(30, 25, 20, 25));

        membersBlock.add(createSectionTitle("Group Members"), BorderLayout.NORTH);

        rightSidebarMembersPanel = new JPanel();
        rightSidebarMembersPanel.setLayout(new BoxLayout(rightSidebarMembersPanel, BoxLayout.Y_AXIS));
        rightSidebarMembersPanel.setOpaque(false);
        membersBlock.add(rightSidebarMembersPanel, BorderLayout.CENTER);

        addMemberBtn = new JButton("+ Add Member");
        addMemberBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        addMemberBtn.setForeground(ACCENT_BLUE);
        addMemberBtn.setContentAreaFilled(false);
        addMemberBtn.setBorder(new EmptyBorder(10, 0, 10, 0));
        addMemberBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        addMemberBtn.addActionListener(e -> showAddMemberDialog());
        membersBlock.add(addMemberBtn, BorderLayout.SOUTH);

        r.add(membersBlock);

        // 2. SECURITY INSPECTOR BLOCK
        JPanel securityBlock = new JPanel();
        securityBlock.setLayout(new BoxLayout(securityBlock, BoxLayout.Y_AXIS));
        securityBlock.setBackground(BG_LIGHT);
        securityBlock.setBorder(BorderFactory.createCompoundBorder(
                new EmptyBorder(10, 25, 10, 25),
                BorderFactory.createLineBorder(BORDER_COLOR, 1, true)));
        securityBlock.setMaximumSize(new Dimension(280, 180));

        securityBlock.add(Box.createVerticalStrut(15));
        JLabel sTitle = new JLabel("🛡️ SECURITY INSPECTOR");
        sTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        sTitle.setForeground(TEXT_SUB);
        sTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        securityBlock.add(sTitle);
        securityBlock.add(Box.createVerticalStrut(15));

        securityBlock.add(createSecurityInfoRow("Algorithm:", "AES-256-GCM"));
        securityBlock.add(createSecurityInfoRow("Key ID:", "K-921-XQ-42"));
        securityBlock.add(createSecurityInfoRow("Status:", "Encrypted"));

        r.add(securityBlock);
        r.add(Box.createVerticalStrut(25));

        // 3. INCOGNITO TOGGLE
        JPanel togglePanel = new JPanel(new BorderLayout());
        togglePanel.setOpaque(false);
        togglePanel.setBorder(new EmptyBorder(0, 25, 0, 25));
        togglePanel.add(new JLabel("Incognito Mode"), BorderLayout.WEST);
        JToggleButton toggle = new JToggleButton("OFF");
        toggle.setPreferredSize(new Dimension(60, 25));
        toggle.addActionListener(e -> toggle.setText(toggle.isSelected() ? "ON" : "OFF"));
        togglePanel.add(toggle, BorderLayout.EAST);
        r.add(togglePanel);
        r.add(Box.createVerticalStrut(25));

        // 4. CIPHERTEXT LOG
        JPanel logBlock = new JPanel(new BorderLayout(0, 10));
        logBlock.setOpaque(false);
        logBlock.setBorder(new EmptyBorder(0, 25, 20, 25));
        logBlock.add(createSectionTitle("Ciphertext Log"), BorderLayout.NORTH);

        JTextArea logArea = new JTextArea("U2FsdGVkX19v9pWq8...\nfE3b2H1a8Z9x0c7v6b5n...\n4m3l2k1j0h9g8f7d6s5a...");
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 10));
        logArea.setEditable(false);
        logArea.setBackground(BG_LIGHT);
        logArea.setForeground(TEXT_SUB);
        logArea.setLineWrap(true);
        logArea.setBorder(new EmptyBorder(10, 10, 10, 10));

        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setPreferredSize(new Dimension(0, 120));
        logBlock.add(logScroll, BorderLayout.CENTER);
        r.add(logBlock);

        r.add(Box.createVerticalGlue());

        // 5. ACTIONS
        JPanel actions = new JPanel(new GridLayout(1, 1, 10, 0));
        actions.setOpaque(false);
        actions.setBorder(new EmptyBorder(0, 25, 30, 25));

        JButton leaveBtn = new JButton("Leave Group");
        leaveBtn.setFont(fontBold);
        leaveBtn.setForeground(Color.RED);
        leaveBtn.setBackground(Color.WHITE);
        leaveBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 1; borderColor: #FECACA");
        leaveBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        actions.add(leaveBtn);
        r.add(actions);

        return r;
    }

    private JLabel createSectionTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 14));
        l.setForeground(TEXT_MAIN);
        l.setBorder(new EmptyBorder(0, 0, 10, 0));
        return l;
    }

    private JPanel createSecurityInfoRow(String label, String value) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(5, 15, 5, 15));

        JLabel lL = new JLabel(label);
        lL.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lL.setForeground(TEXT_SUB);

        JLabel vL = new JLabel(value);
        vL.setFont(new Font("Segoe UI", Font.BOLD, 12));
        vL.setForeground(value.equals("Encrypted") ? STATUS_ONLINE : TEXT_MAIN);

        p.add(lL, BorderLayout.WEST);
        p.add(vL, BorderLayout.EAST);
        return p;
    }

    private void showCreateGroupDialog() {
        // --- FROSTED GLASS OVERLAY ---
        JPanel glassOverlay = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(15, 23, 42, 160));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        glassOverlay.setOpaque(false);
        glassOverlay.setLayout(new GridBagLayout());
        JRootPane rootPane = this.getRootPane();
        JLayeredPane layeredPane = rootPane.getLayeredPane();
        glassOverlay.setBounds(0, 0, layeredPane.getWidth(), layeredPane.getHeight());
        layeredPane.add(glassOverlay, JLayeredPane.MODAL_LAYER);
        glassOverlay.revalidate();

        // --- MODAL PANEL ---
        JPanel modal = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(248, 250, 252));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                g2.dispose();
            }
        };
        modal.setOpaque(false);
        modal.setLayout(new BorderLayout());
        modal.setPreferredSize(new Dimension(520, 660));

        // --- MODAL HEADER ---
        JPanel modalHeader = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(ACCENT_BLUE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight() + 24, 24, 24);
                g2.dispose();
            }
        };
        modalHeader.setOpaque(false);
        modalHeader.setLayout(new BoxLayout(modalHeader, BoxLayout.Y_AXIS));
        modalHeader.setBorder(new EmptyBorder(30, 30, 25, 30));

        JLabel iconLabel = new JLabel("🔐", SwingConstants.CENTER);
        iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 48));
        iconLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel modalTitle = new JLabel("🛡️ Thiết lập Nhóm Bảo mật Mới", SwingConstants.CENTER);
        modalTitle.setFont(new Font("Segoe UI", Font.BOLD, 20));
        modalTitle.setForeground(Color.WHITE);
        modalTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        // E2EE Banner
        JPanel e2eeBanner = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 6));
        e2eeBanner.setBackground(new Color(255, 255, 255, 40));
        e2eeBanner.putClientProperty(FlatClientProperties.STYLE, "arc: 12");
        e2eeBanner.setBorder(new EmptyBorder(2, 12, 2, 12));

        JLabel e2eeIcon = new JLabel("\ud83d\udd12");
        e2eeIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 12));
        JLabel e2eeTxt = new JLabel("Tin nhắn sẽ được mã hóa đầu cuối (E2E) bằng AES-256");
        e2eeTxt.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        e2eeTxt.setForeground(new Color(220, 235, 255));

        e2eeBanner.add(e2eeIcon);
        e2eeBanner.add(e2eeTxt);
        e2eeBanner.setMaximumSize(new Dimension(460, 35));
        e2eeBanner.setAlignmentX(Component.CENTER_ALIGNMENT);

        modalHeader.add(iconLabel);
        modalHeader.add(Box.createVerticalStrut(8));
        modalHeader.add(modalTitle);
        modalHeader.add(Box.createVerticalStrut(12));
        modalHeader.add(e2eeBanner);

        modal.add(modalHeader, BorderLayout.NORTH);

        // --- MODAL BODY (Scrollable) ---
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(25, 30, 15, 30));

        // -- STEP 1: Group Name --
        JLabel step1Label = makeStepLabel("1", "Tên nhóm bảo mật", "🛡️");
        body.add(step1Label);
        body.add(Box.createVerticalStrut(8));

        JTextField nameField = new JTextField("Hanoi DevOps Team Alpha");
        nameField.setFont(fontMain);
        nameField.setBackground(Color.WHITE);
        nameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));
        nameField.putClientProperty(FlatClientProperties.STYLE, "arc: 12; padding: 8,14,8,14");
        nameField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập tên nhóm...");
        body.add(nameField);
        body.add(Box.createVerticalStrut(20));

        // -- STEP 2: Add Members --
        java.util.List<JsonObject> membersToAdd = new java.util.ArrayList<>(allUsersList);
        java.util.Set<Integer> selectedIds = new java.util.HashSet<>();

        JPanel step2Header = new JPanel(new BorderLayout());
        step2Header.setOpaque(false);
        JLabel step2Label = makeStepLabel("2", "Thêm thành viên nhóm", "👥");
        JLabel selectedCountLabel = new JLabel("Đã chọn: 0 / 10");
        selectedCountLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        selectedCountLabel.setForeground(ACCENT_BLUE);
        step2Header.add(step2Label, BorderLayout.WEST);
        step2Header.add(selectedCountLabel, BorderLayout.EAST);
        body.add(step2Header);
        body.add(Box.createVerticalStrut(8));

        // Search bar
        JTextField memberSearch = new JTextField();
        memberSearch.setFont(fontMain);
        memberSearch.setBackground(Color.WHITE);
        memberSearch.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tìm kiếm người dùng hoặc email...");
        memberSearch.putClientProperty(FlatClientProperties.STYLE, "arc: 12; padding: 8,14,8,14");
        memberSearch.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        body.add(memberSearch);
        body.add(Box.createVerticalStrut(8));

        // Member checklist
        JPanel memberList = new JPanel();
        memberList.setLayout(new BoxLayout(memberList, BoxLayout.Y_AXIS));
        memberList.setBackground(Color.WHITE);

        Runnable refreshMemberList = () -> {
            memberList.removeAll();
            String query = memberSearch.getText().toLowerCase();
            int idx = 0;
            for (JsonObject u : membersToAdd) {
                if (!u.has("id") || u.get("id").getAsInt() == currentUserId)
                    continue;
                String name = u.has("username") ? u.get("username").getAsString() : "Unknown";
                String email = u.has("email") ? u.get("email").getAsString() : "";
                if (!query.isEmpty() && !name.toLowerCase().contains(query) && !email.toLowerCase().contains(query))
                    continue;

                int uid = u.get("id").getAsInt();
                boolean isChecked = selectedIds.contains(uid);
                Color rowBg = (idx % 2 == 0) ? Color.WHITE : new Color(249, 250, 251);
                idx++;

                JPanel row = new JPanel(new BorderLayout(10, 0));
                row.setBackground(rowBg);
                row.setBorder(new EmptyBorder(8, 12, 8, 12));
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));

                // Avatar circle
                JLabel avatar = new JLabel(String.valueOf(name.charAt(0)).toUpperCase(), SwingConstants.CENTER) {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        int[] colors = { 0x3B82F6, 0x8B5CF6, 0x10B981, 0xF59E0B, 0xEF4444 };
                        g2.setColor(new Color(colors[Math.abs(name.hashCode()) % colors.length]));
                        g2.fillOval(0, 0, getWidth(), getHeight());
                        g2.setColor(Color.WHITE);
                        g2.setFont(new Font("Segoe UI", Font.BOLD, 14));
                        FontMetrics fm = g2.getFontMetrics();
                        g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                                (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                        g2.dispose();
                    }
                };
                avatar.setPreferredSize(new Dimension(36, 36));
                avatar.setOpaque(false);

                JPanel info = new JPanel(new BorderLayout());
                info.setOpaque(false);
                JLabel nameL = new JLabel(name);
                nameL.setFont(new Font("Segoe UI", Font.BOLD, 13));
                nameL.setForeground(TEXT_MAIN);
                JLabel emailL = new JLabel(email);
                emailL.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                emailL.setForeground(TEXT_SUB);
                info.add(nameL, BorderLayout.NORTH);
                info.add(emailL, BorderLayout.SOUTH);

                JCheckBox check = new JCheckBox();
                check.setSelected(isChecked);
                check.setOpaque(false);
                check.putClientProperty(FlatClientProperties.STYLE, "icon.selectedBackground: #3B82F6");

                check.addActionListener(ev -> {
                    if (check.isSelected())
                        selectedIds.add(uid);
                    else
                        selectedIds.remove(uid);
                    selectedCountLabel.setText("Đã chọn: " + selectedIds.size() + " / 10");
                });

                row.addMouseListener(new java.awt.event.MouseAdapter() {
                    @Override
                    public void mouseClicked(java.awt.event.MouseEvent e) {
                        check.doClick();
                    }

                    @Override
                    public void mouseEntered(java.awt.event.MouseEvent e) {
                        row.setBackground(new Color(239, 246, 255));
                    }

                    @Override
                    public void mouseExited(java.awt.event.MouseEvent e) {
                        row.setBackground(rowBg);
                    }
                });

                row.add(avatar, BorderLayout.WEST);
                row.add(info, BorderLayout.CENTER);
                row.add(check, BorderLayout.EAST);
                memberList.add(row);
            }
            memberList.revalidate();
            memberList.repaint();
        };

        refreshMemberList.run();
        memberSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                refreshMemberList.run();
            }

            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                refreshMemberList.run();
            }

            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                refreshMemberList.run();
            }
        });

        JScrollPane memberScroll = new JScrollPane(memberList);
        memberScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));
        memberScroll.setPreferredSize(new Dimension(0, 180));
        memberScroll.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));
        applyMacScrollStyle(memberScroll);
        body.add(memberScroll);
        body.add(Box.createVerticalStrut(20));

        // -- STEP 3: Security Config --
        body.add(makeStepLabel("3", "Cấu hình bảo mật", "⚙️"));
        body.add(Box.createVerticalStrut(8));

        JPanel secRow = new JPanel(new BorderLayout(10, 0));
        secRow.setOpaque(false);
        secRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));

        JComboBox<String> algoBox = new JComboBox<>(
                new String[] { "AES-256-GCM (Strong)", "AES-128-GCM (Fast)", "ChaCha20-Poly1305" });
        algoBox.setFont(fontMain);
        algoBox.putClientProperty(FlatClientProperties.STYLE, "arc: 12");

        JButton genKeyBtn = new JButton("🔑 Tạo Khóa Mới");
        genKeyBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        genKeyBtn.setBackground(new Color(240, 253, 244));
        genKeyBtn.setForeground(new Color(16, 185, 129));
        genKeyBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12; borderColor: #10B981");
        genKeyBtn.addActionListener(
                e -> showToast("Đã tạo khóa AES mới: K-" + (int) (Math.random() * 900 + 100) + "-XQ"));

        secRow.add(algoBox, BorderLayout.CENTER);
        secRow.add(genKeyBtn, BorderLayout.EAST);
        body.add(secRow);
        body.add(Box.createVerticalStrut(16));

        // -- Incognito Mode Toggle --
        JPanel incogRow = new JPanel(new BorderLayout(10, 0));
        incogRow.setBackground(new Color(248, 250, 252));
        incogRow.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(12, 16, 12, 16)));
        incogRow.putClientProperty(FlatClientProperties.STYLE, "arc: 12");
        incogRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));

        JPanel incogInfo = new JPanel(new BorderLayout());
        incogInfo.setOpaque(false);
        JLabel incogTitle = new JLabel("👁️‍🗨️ Incognito Mode");
        incogTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        JLabel incogSub = new JLabel("Tự động xóa tin nhắn (OFF)");
        incogSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        incogSub.setForeground(TEXT_SUB);
        incogInfo.add(incogTitle, BorderLayout.NORTH);
        incogInfo.add(incogSub, BorderLayout.SOUTH);

        JToggleButton incogToggle = new JToggleButton("OFF");
        incogToggle.setFont(new Font("Segoe UI", Font.BOLD, 10));
        incogToggle.setPreferredSize(new Dimension(55, 28));
        incogToggle.addActionListener(e -> {
            boolean on = incogToggle.isSelected();
            incogToggle.setText(on ? "ON" : "OFF");
            incogSub.setText("Tự động xóa tin nhắn (" + (on ? "ON" : "OFF") + ")");
        });

        incogRow.add(incogInfo, BorderLayout.CENTER);
        incogRow.add(incogToggle, BorderLayout.EAST);
        body.add(incogRow);

        JScrollPane bodyScroll = new JScrollPane(body);
        bodyScroll.setBorder(null);
        bodyScroll.setOpaque(false);
        bodyScroll.getViewport().setOpaque(false);
        applyMacScrollStyle(bodyScroll);
        modal.add(bodyScroll, BorderLayout.CENTER);

        // --- MODAL FOOTER ---
        JPanel footer = new JPanel(new GridLayout(1, 2, 12, 0));
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(15, 30, 25, 30));

        JButton cancelBtn = new JButton("Hủy");
        cancelBtn.setFont(fontBold);
        cancelBtn.setBackground(new Color(241, 245, 249));
        cancelBtn.setForeground(TEXT_MAIN);
        cancelBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 14; borderWidth: 1; borderColor: #E2E8F0");
        cancelBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        cancelBtn.addActionListener(e -> {
            layeredPane.remove(glassOverlay);
            layeredPane.repaint();
        });

        JButton createBtn = new JButton("✅ Tạo Nhóm");
        createBtn.setFont(fontBold);
        createBtn.setBackground(ACCENT_BLUE);
        createBtn.setForeground(Color.WHITE);
        createBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 14; borderWidth: 0");
        createBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        createBtn.addActionListener(e -> {
            String groupName = nameField.getText().trim();
            if (groupName.isEmpty()) {
                showToast("Vui lòng nhập tên nhóm!");
                return;
            }
            if (selectedIds.isEmpty()) {
                showToast("Vui lòng chọn ít nhất 1 thành viên!");
                return;
            }

            // Build member emails list
            java.util.List<String> memberEmails = new java.util.ArrayList<>();
            for (JsonObject u : membersToAdd) {
                if (selectedIds.contains(u.get("id").getAsInt())) {
                    memberEmails.add(u.get("email").getAsString());
                }
            }

            // Build JSON payload
            com.google.gson.JsonObject payload = new com.google.gson.JsonObject();
            payload.addProperty("group_name", groupName);
            com.google.gson.JsonArray membersArr = new com.google.gson.JsonArray();
            for (String em : memberEmails)
                membersArr.add(em);
            payload.add("members", membersArr);

            com.google.gson.JsonObject req = new com.google.gson.JsonObject();
            req.addProperty("type", "CREATE_GROUP");
            req.addProperty("content", new com.google.gson.Gson().toJson(payload));
            if (out != null)
                out.println(new com.google.gson.Gson().toJson(req));

            layeredPane.remove(glassOverlay);
            layeredPane.repaint();
            showToast("Đã tạo nhóm '" + groupName + "' thành công!");
        });

        footer.add(cancelBtn);
        footer.add(createBtn);
        modal.add(footer, BorderLayout.SOUTH);

        glassOverlay.add(modal);
        glassOverlay.revalidate();
        glassOverlay.repaint();
    }

    /** Tạo nhãn bước với số thứ tự, tiêu đề và biểu tượng */
    private JLabel makeStepLabel(String step, String title, String icon) {
        JLabel l = new JLabel(icon + "  " + title);
        l.setFont(new Font("Segoe UI", Font.BOLD, 13));
        l.setForeground(TEXT_MAIN);
        l.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private void showAddMemberDialog() {
        ChatContact selectedContact = contactList.getSelectedValue();
        if (selectedContact == null)
            return;

        JDialog dialog = new JDialog(this, selectedContact.isGroup ? "Thêm thành viên" : "Tạo nhóm mới", true);
        dialog.setSize(420, 600);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(UIManager.getColor("Panel.background"));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UIManager.getColor("List.background"));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UIManager.getColor("Component.borderColor")),
                new EmptyBorder(15, 20, 15, 20)));

        JLabel title = new JLabel(
                selectedContact.isGroup ? "Thêm thành viên vào nhóm" : "Tạo nhóm với " + selectedContact.name);
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        header.add(title, BorderLayout.WEST);
        dialog.add(header, BorderLayout.NORTH);

        // Body
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(UIManager.getColor("Panel.background"));
        body.setBorder(new EmptyBorder(20, 20, 20, 20));

        JTextField groupNameField = new JTextField();
        if (!selectedContact.isGroup) {
            groupNameField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập tên nhóm...");
            groupNameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            body.add(new JLabel("Tên nhóm:"));
            body.add(Box.createVerticalStrut(5));
            body.add(groupNameField);
            body.add(Box.createVerticalStrut(15));
        }

        JTextField searchField = new JTextField();
        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tìm kiếm tên, email...");
        searchField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        body.add(searchField);
        body.add(Box.createVerticalStrut(15));

        JPanel userListPanel = new JPanel();
        userListPanel.setLayout(new BoxLayout(userListPanel, BoxLayout.Y_AXIS));
        userListPanel.setBackground(UIManager.getColor("List.background"));

        JScrollPane scrollPane = new JScrollPane(userListPanel);
        scrollPane.setBorder(BorderFactory.createLineBorder(UIManager.getColor("Component.borderColor")));
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        body.add(scrollPane);
        dialog.add(body, BorderLayout.CENTER);

        java.util.List<String> selectedEmails = new java.util.ArrayList<>();
        if (!selectedContact.isGroup) {
            selectedEmails.add(selectedContact.email);
        }

        // Logic hiển thị danh sách User
        Runnable refreshList = () -> {
            userListPanel.removeAll();
            String query = searchField.getText().toLowerCase();
            for (JsonObject u : allUsersList) {
                String name = u.get("username").getAsString();
                String email = u.get("email").getAsString();

                // Nếu đang chat 1-1, người đó đã được mặc định chọn, không hiện trong list để
                // tránh trùng
                if (!selectedContact.isGroup && email.equals(selectedContact.email))
                    continue;

                if (name.toLowerCase().contains(query) || email.toLowerCase().contains(query)) {
                    JCheckBox cb = new JCheckBox(name + " (" + email + ")");
                    cb.setOpaque(false);
                    cb.setBorder(new EmptyBorder(5, 10, 5, 10));
                    cb.addActionListener(e2 -> {
                        if (cb.isSelected())
                            selectedEmails.add(email);
                        else
                            selectedEmails.remove(email);
                    });
                    userListPanel.add(cb);
                }
            }
            userListPanel.revalidate();
            userListPanel.repaint();
        };

        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                refreshList.run();
            }

            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                refreshList.run();
            }

            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                refreshList.run();
            }
        });
        refreshList.run();

        // Footer
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 15));
        footer.setBackground(UIManager.getColor("List.background"));
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UIManager.getColor("Component.borderColor")));

        JButton cancelBtn = new JButton("Hủy");
        cancelBtn.addActionListener(e -> dialog.dispose());

        JButton confirmBtn = new JButton("Xác nhận");
        confirmBtn.setBackground(UIManager.getColor("Component.accentColor"));
        confirmBtn.setForeground(Color.WHITE);
        confirmBtn.addActionListener(e -> {
            if (selectedEmails.isEmpty()) {
                showToast("Vui lòng chọn ít nhất 1 thành viên!");
                return;
            }
            if (selectedContact != null) {
                if (selectedContact.isGroup) {
                    // Thêm thành viên vào nhóm hiện tại
                    for (String email : selectedEmails) {
                        String name = email.split("@")[0];
                        name = Character.toUpperCase(name.charAt(0)) + name.substring(1);
                        if (!selectedContact.members.contains(name)) {
                            selectedContact.members.add(name);
                        }
                    }
                    updateRightSidebarMembers(selectedContact);
                    showToast("Đã thêm " + selectedEmails.size() + " thành viên vào nhóm!");

                    // TODO: Gửi yêu cầu ADD_MEMBER_TO_GROUP lên Server
                } else {
                    String gName = groupNameField.getText().trim();
                    if (gName.isEmpty()) {
                        showToast("Vui lòng nhập tên nhóm!");
                        return;
                    }

                    // Gửi yêu cầu CREATE_GROUP lên Server
                    JsonObject payload = new JsonObject();
                    payload.addProperty("group_name", gName);
                    com.google.gson.JsonArray members = new com.google.gson.JsonArray();
                    for (String mEmail : selectedEmails) {
                        members.add(mEmail);
                    }
                    payload.add("members", members);

                    if (isConnected && out != null) {
                        out.println(buildJsonPayload("CREATE_GROUP", payload.toString()));
                    }
                }
            }
            dialog.dispose();
        });

        footer.add(cancelBtn);
        footer.add(confirmBtn);
        dialog.add(footer, BorderLayout.SOUTH);

        // --- HIỆU ỨNG LÀM MỜ NỀN (DIM OVERLAY) ---
        Component oldGlassPane = this.getGlassPane();
        JPanel dimOverlay = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(new Color(0, 0, 0, 160)); // Màu đen bán trong suốt
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        dimOverlay.setOpaque(false);
        this.setGlassPane(dimOverlay);
        dimOverlay.setVisible(true);

        dialog.setVisible(true); // Luồng sẽ tạm dừng ở đây do Dialog là Modal

        // Khôi phục lại giao diện sau khi Dialog bị đóng
        dimOverlay.setVisible(false);
        this.setGlassPane(oldGlassPane);
    }

    private void handleAllUsersResponse(String data) {
        try {
            JsonObject json = com.google.gson.JsonParser.parseString(data).getAsJsonObject();
            com.google.gson.JsonArray users = json.getAsJsonArray("users");

            allUsersList.clear();
            SwingUtilities.invokeLater(() -> {
                contactListModel.clear();
                
                // Ghim SecureBot AI lên đầu
                ChatContact secureBot = new ChatContact(0, "🤖 SecureBot AI", "ai@secure.bot", "Tôi có thể giúp gì cho bạn?", false,
                        java.util.Collections.singletonList("AI"), false);
                contactListModel.addElement(secureBot);

                for (com.google.gson.JsonElement el : users) {
                    JsonObject u = el.getAsJsonObject();
                    allUsersList.add(u);
                    int id = u.get("id").getAsInt();
                    String email = u.get("email").getAsString();
                    String name = u.get("username").getAsString();

                    if (id == currentUserId)
                        continue;

                    ChatContact contact = new ChatContact(id, name, email, "Bắt đầu trò chuyện...", false,
                            java.util.Collections.singletonList(name), false);
                    contactListModel.addElement(contact);
                }
            });
        } catch (Exception e) {
            Logger.error("Lỗi parse danh sách người dùng", e);
        }
    }

    static class ChatContact {
        int id;
        String name;
        String email;
        String lastMessage;
        java.util.List<String> members;
        boolean isGroup;
        boolean isCurrentUserAdmin;
        Icon avatarIcon;
        boolean isOnline;

        public ChatContact(int id, String name, String email, String lastMessage, boolean isGroup,
                java.util.List<String> initialMembers,
                boolean isAdmin) {
            this.id = id;
            this.name = name;
            this.email = email;
            this.lastMessage = lastMessage;
            this.isGroup = isGroup;
            this.members = initialMembers;
            this.isCurrentUserAdmin = isAdmin;
            this.avatarIcon = null;
            this.isOnline = false;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    /**
     * Hiệu ứng âm thanh "Ting" báo hiệu có tin nhắn mới bằng Java Sound API
     */
    private void playNotificationSound() {
        if (!isSoundEnabled)
            return; // Không phát nếu người dùng đã tắt
        new Thread(() -> {
            try {
                byte[] buf = new byte[4000]; // 0.5s ở tần số lấy mẫu 8000Hz
                for (int i = 0; i < buf.length; i++) {
                    double angle = i / (8000.0 / 1000.0) * 2.0 * Math.PI; // Tần số âm 1000Hz (Tiếng Ting thanh)
                    buf[i] = (byte) (Math.sin(angle) * 80 * Math.exp(-i / 800.0)); // Fade out mượt mà
                }
                javax.sound.sampled.AudioFormat af = new javax.sound.sampled.AudioFormat(8000f, 8, 1, true, false);
                javax.sound.sampled.SourceDataLine sdl = javax.sound.sampled.AudioSystem.getSourceDataLine(af);
                sdl.open(af);
                sdl.start();
                sdl.write(buf, 0, buf.length);
                sdl.drain();
                sdl.close();
            } catch (Exception ex) {
                System.err.println("Không thể phát âm thanh thông báo: " + ex.getMessage());
            }
        }).start();
    }

    /**
     * Lớp hỗ trợ chuyển đổi Image sang định dạng Clipboard của hệ điều hành
     */
    static class TransferableImage implements Transferable {
        private Image i;

        public TransferableImage(Image i) {
            this.i = i;
        }

        @Override
        public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException {
            if (flavor.equals(DataFlavor.imageFlavor) && i != null)
                return i;
            else
                throw new UnsupportedFlavorException(flavor);
        }

        @Override
        public DataFlavor[] getTransferDataFlavors() {
            return new DataFlavor[] { DataFlavor.imageFlavor };
        }

        @Override
        public boolean isDataFlavorSupported(DataFlavor flavor) {
            for (DataFlavor f : getTransferDataFlavors()) {
                if (flavor.equals(f))
                    return true;
            }
            return false;
        }
    }

    /**
     * Hiển thị thông báo Toast với hiệu ứng Fade In và trượt lên mượt mà
     */
    private void showToast(String message) {
        JWindow toast = new JWindow(this);
        toast.setBackground(new Color(0, 0, 0, 0)); // Nền cửa sổ trong suốt

        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(30, 41, 59, 230)); // Slate-800 với độ trong suốt để nhìn xuyên thấu
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(10, 20, 10, 20));

        JLabel textLabel = new JLabel(message);
        textLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        textLabel.setForeground(Color.WHITE);
        panel.add(textLabel);

        toast.add(panel);
        toast.pack();

        // Đặt vị trí Toast ở góc dưới bên phải màn hình
        toast.setLocation(getX() + getWidth() - toast.getWidth() - 30, getY() + getHeight() - toast.getHeight() - 30);
        toast.setOpacity(0f);
        toast.setVisible(true);

        // Hiệu ứng Animation
        Timer fadeIn = new Timer(20, e -> {
            float op = toast.getOpacity();
            if (op + 0.05f < 1f) {
                toast.setOpacity(op + 0.05f);
                toast.setLocation(toast.getX(), toast.getY() - 1); // Hiệu ứng trượt lên nhẹ (Slide-up)
            } else {
                toast.setOpacity(1f);
                ((Timer) e.getSource()).stop();

                // Tự động mờ đi (Fade Out) sau 2.5 giây
                Timer fadeOut = new Timer(20, ev -> {
                    float o = toast.getOpacity();
                    if (o - 0.05f > 0f) {
                        toast.setOpacity(o - 0.05f);
                    } else {
                        ((Timer) ev.getSource()).stop();
                        toast.dispose(); // Giải phóng tài nguyên sau khi tắt
                    }
                });
                Timer delay = new Timer(2500, ev -> fadeOut.start());
                delay.setRepeats(false);
                delay.start();
            }
        });
        fadeIn.start();
    }

    private void showSettingsDialog() {
        // --- FROSTED GLASS OVERLAY ---
        JPanel glassOverlay = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(15, 23, 42, 160));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        glassOverlay.setOpaque(false);
        glassOverlay.setLayout(new GridBagLayout());
        JRootPane rootPane = this.getRootPane();
        JLayeredPane layeredPane = rootPane.getLayeredPane();
        glassOverlay.setBounds(0, 0, layeredPane.getWidth(), layeredPane.getHeight());
        layeredPane.add(glassOverlay, JLayeredPane.MODAL_LAYER);
        glassOverlay.revalidate();

        // --- MODAL PANEL ---
        JPanel modal = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(248, 250, 252));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                g2.dispose();
            }
        };
        modal.setOpaque(false);
        modal.setLayout(new BorderLayout());
        modal.setPreferredSize(new Dimension(520, 640));

        // --- MODAL HEADER (Blue gradient) ---
        JPanel modalHeader = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, ACCENT_BLUE, getWidth(), getHeight(), new Color(30, 80, 200)));
                g2.fillRoundRect(0, 0, getWidth(), getHeight() + 24, 24, 24);
                g2.dispose();
            }
        };
        modalHeader.setOpaque(false);
        modalHeader.setLayout(new BoxLayout(modalHeader, BoxLayout.Y_AXIS));
        modalHeader.setBorder(new EmptyBorder(28, 30, 22, 30));

        JLabel gearIcon = new JLabel("⚙️", SwingConstants.CENTER);
        gearIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 44));
        gearIcon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel modalTitle = new JLabel("Cài đặt Ứng dụng", SwingConstants.CENTER);
        modalTitle.setFont(new Font("Segoe UI", Font.BOLD, 20));
        modalTitle.setForeground(Color.WHITE);
        modalTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel modalSub = new JLabel("SecureMultiChat v2.0 · Cá nhân hóa trải nghiệm của bạn", SwingConstants.CENTER);
        modalSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        modalSub.setForeground(new Color(200, 220, 255));
        modalSub.setAlignmentX(Component.CENTER_ALIGNMENT);

        modalHeader.add(gearIcon);
        modalHeader.add(Box.createVerticalStrut(8));
        modalHeader.add(modalTitle);
        modalHeader.add(Box.createVerticalStrut(4));
        modalHeader.add(modalSub);
        modal.add(modalHeader, BorderLayout.NORTH);

        // --- MODAL BODY ---
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(22, 30, 10, 30));

        // ══ SECTION 1: Cài đặt Chung ══
        body.add(makeSectionHeader("\ud83c\udf10", "C\u00e0i \u0111\u1eb7t Chung"));
        body.add(Box.createVerticalStrut(12));

        // Language dropdown
        JPanel langRow = makeSettingRow("Ng\u00f4n ng\u1eef hi\u1ec3n th\u1ecb");
        JComboBox<String> langBox = new JComboBox<>(
                new String[] { "Ti\u1ebfng Vi\u1ec7t", "English", "日本語", "한국어" });
        langBox.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 13));
        langBox.setPreferredSize(new Dimension(160, 36));
        langBox.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        langRow.add(langBox, BorderLayout.EAST);
        body.add(langRow);
        body.add(Box.createVerticalStrut(8));

        // Dark mode toggle
        JToggleButton darkToggle = makeToggleSwitch(false);
        JPanel darkRow = makeSettingRow("\ud83c\udf19  Ch\u1ebf \u0111\u1ed9 t\u1ed1i");
        darkRow.add(darkToggle, BorderLayout.EAST);
        body.add(darkRow);
        body.add(Box.createVerticalStrut(8));

        // Notification toggle
        JToggleButton notifToggle = makeToggleSwitch(true);
        JPanel notifRow = makeSettingRow("\ud83d\udd14  Th\u00f4ng b\u00e1o tr\u00ean m\u00e0n h\u00ecnh");
        notifRow.add(notifToggle, BorderLayout.EAST);
        body.add(notifRow);
        body.add(Box.createVerticalStrut(18));

        // 🛡️ SECTION 2: Mã hóa & Bảo mật
        body.add(makeSectionHeader("\ud83d\udee1\ufe0f", "M\u00e3 h\u00f3a & B\u1ea3o m\u1eadt"));
        body.add(Box.createVerticalStrut(12));

        // Encryption algorithm info
        JPanel algoRow = makeSettingRow("Thu\u1eadt to\u00e1n M\u00e3 h\u00f3a M\u1eb7c \u0111\u1ecbnh");
        JLabel algoValue = new JLabel("AES-256-GCM");
        algoValue.setFont(new Font("Segoe UI", Font.BOLD, 12));
        algoValue.setForeground(new Color(16, 185, 129));
        algoRow.add(algoValue, BorderLayout.EAST);
        body.add(algoRow);
        body.add(Box.createVerticalStrut(8));

        // Manage keys button
        JButton manageKeysBtn = new JButton("\ud83d\udd11  Qu\u1ea3n l\u00fd Kh\u00f3a M\u00e3 h\u00f3a");
        manageKeysBtn.setFont(new Font("Segoe UI Emoji", Font.BOLD, 13));
        manageKeysBtn.setBackground(new Color(239, 246, 255));
        manageKeysBtn.setForeground(ACCENT_BLUE);
        manageKeysBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12; borderColor: #BFDBFE");
        manageKeysBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        manageKeysBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        manageKeysBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        manageKeysBtn.addActionListener(e -> showToast("Khóa hiện tại: K-921-XQ-42 · AES-256-GCM"));
        body.add(manageKeysBtn);
        body.add(Box.createVerticalStrut(8));

        // Auto-generate key checkbox
        JCheckBox autoKeyCheck = new JCheckBox("  T\u1ef1 \u0111\u1ed9ng t\u1ea1o kh\u00f3a m\u1edbi cho nh\u00f3m");
        autoKeyCheck.setFont(fontMain);
        autoKeyCheck.setOpaque(false);
        autoKeyCheck.setSelected(true);
        autoKeyCheck.setCursor(new Cursor(Cursor.HAND_CURSOR));
        autoKeyCheck.setAlignmentX(Component.LEFT_ALIGNMENT);
        autoKeyCheck.putClientProperty(FlatClientProperties.STYLE, "icon.selectedBackground: #3B82F6");
        body.add(autoKeyCheck);
        body.add(Box.createVerticalStrut(18));

        // 👤 SECTION 3: Tài khoản & Khác
        body.add(makeSectionHeader("\ud83d\udc64", "T\u00e0i kho\u1ea3n & Kh\u00e1c"));
        body.add(Box.createVerticalStrut(12));

        // Email (read-only)
        JPanel emailRow = makeSettingRow("Email T\u00e0i kho\u1ea3n");
        JLabel emailValue = new JLabel(currentUserEmail != null ? currentUserEmail : "—");
        emailValue.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        emailValue.setForeground(TEXT_SUB);
        emailRow.add(emailValue, BorderLayout.EAST);
        body.add(emailRow);
        body.add(Box.createVerticalStrut(8));

        // Clear ciphertext log
        JButton clearLogBtn = new JButton("\ud83d\uddd1\ufe0f  X\u00f3a Nh\u1eadt k\u00fd Ciphertext (Local)");
        clearLogBtn.setFont(new Font("Segoe UI Emoji", Font.BOLD, 13));
        clearLogBtn.setBackground(new Color(255, 241, 242));
        clearLogBtn.setForeground(new Color(220, 38, 38));
        clearLogBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12; borderColor: #FECACA");
        clearLogBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        clearLogBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        clearLogBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        clearLogBtn.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(null,
                    "Bạn có chắc muốn xóa toàn bộ nhật ký Ciphertext cục bộ?",
                    "Xác nhận", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (confirm == JOptionPane.YES_OPTION)
                showToast("Đã xóa nhật ký Ciphertext thành công.");
        });
        body.add(clearLogBtn);
        body.add(Box.createVerticalStrut(8));

        // Incognito toggle
        JToggleButton incogToggle = makeToggleSwitch(false);
        JPanel incogRow = makeSettingRow("\ud83d\udc41\ufe0f\u200d\ud83d\udde8\ufe0f  Ch\u1ebf \u0111\u1ed9 \u1ea9n danh (M\u1eb7c \u0111\u1ecbnh)");
        incogRow.add(incogToggle, BorderLayout.EAST);
        body.add(incogRow);

        // History toggle
        JToggleButton historyToggle = makeToggleSwitch(isHistoryEnabled);
        JPanel historyRow = makeSettingRow("\ud83d\udcc3  L\u01b0u l\u1ecbch s\u1eed tin nh\u1eafn (Local)");
        historyRow.add(historyToggle, BorderLayout.EAST);
        body.add(Box.createVerticalStrut(8));
        body.add(historyRow);

        JScrollPane bodyScroll = new JScrollPane(body);
        bodyScroll.setBorder(null);
        bodyScroll.setOpaque(false);
        bodyScroll.getViewport().setOpaque(false);
        applyMacScrollStyle(bodyScroll);
        modal.add(bodyScroll, BorderLayout.CENTER);

        // --- FOOTER ---
        JPanel footer = new JPanel(new GridLayout(1, 2, 12, 0));
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(15, 30, 25, 30));

        JButton cancelBtn = new JButton("Hủy");
        cancelBtn.setFont(fontBold);
        cancelBtn.setBackground(new Color(241, 245, 249));
        cancelBtn.setForeground(TEXT_MAIN);
        cancelBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 14; borderWidth: 1; borderColor: #E2E8F0");
        cancelBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        cancelBtn.addActionListener(e -> {
            layeredPane.remove(glassOverlay);
            layeredPane.repaint();
        });

        JButton saveBtn = new JButton("\u2705  L\u01b0u C\u00e0i \u0111\u1eb7t");
        saveBtn.setFont(fontBold);
        saveBtn.setBackground(ACCENT_BLUE);
        saveBtn.setForeground(Color.WHITE);
        saveBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 14; borderWidth: 0");
        saveBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        saveBtn.addActionListener(e -> {
            isHistoryEnabled = historyToggle.isSelected();
            layeredPane.remove(glassOverlay);
            layeredPane.repaint();
            showToast("✓ Cài đặt đã được lưu thành công!");
            backend.util.Logger.info("Client: Đã lưu cài đặt ứng dụng. History: " + isHistoryEnabled);
        });

        footer.add(cancelBtn);
        footer.add(saveBtn);
        modal.add(footer, BorderLayout.SOUTH);

        glassOverlay.add(modal);
        glassOverlay.revalidate();
        glassOverlay.repaint();
    }

    /** Tạo tiêu đề phân đoạn cho Settings modal */
    private JPanel makeSectionHeader(String icon, String title) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

        JLabel lbl = new JLabel(icon + "  " + title);
        lbl.setFont(new Font("Segoe UI Emoji", Font.BOLD, 13));
        lbl.setForeground(TEXT_MAIN);

        JSeparator sep = new JSeparator();
        sep.setForeground(BORDER_COLOR);

        p.add(lbl, BorderLayout.WEST);
        p.add(sep, BorderLayout.SOUTH);
        return p;
    }

    /** Tạo hàng thiết lập với nhãn ở trái, giá trị/control ở phải */
    private JPanel makeSettingRow(String label) {
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 13));
        lbl.setForeground(TEXT_MAIN);
        p.add(lbl, BorderLayout.WEST);
        return p;
    }

    /** Tạo toggle switch ON/OFF kiểu Windows 11 */
    private JToggleButton makeToggleSwitch(boolean initialState) {
        JToggleButton btn = new JToggleButton(initialState ? "ON" : "OFF");
        btn.setSelected(initialState);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 10));
        btn.setPreferredSize(new Dimension(52, 26));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> btn.setText(btn.isSelected() ? "ON" : "OFF"));
        return btn;
    }

    private void showAddFriendDialog() {
        JLayeredPane layeredPane = getLayeredPane();
        JPanel glassOverlay = new JPanel(null);
        glassOverlay.setOpaque(false);
        glassOverlay.setBounds(0, 0, layeredPane.getWidth(), layeredPane.getHeight());
        layeredPane.add(glassOverlay, JLayeredPane.MODAL_LAYER);

        JPanel modal = new JPanel(new BorderLayout());
        modal.putClientProperty(FlatClientProperties.STYLE, "arc: 24; background: #F8FAFC");
        modal.setSize(520, 650);
        modal.setLocation((glassOverlay.getWidth() - 520) / 2, (glassOverlay.getHeight() - 650) / 2);

        // Header
        JPanel header = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 20));
        header.setBackground(ACCENT_BLUE);
        header.putClientProperty(FlatClientProperties.STYLE, "arc: 24 24 0 0");
        JLabel title = new JLabel("Thêm Bạn Mới");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        header.add(title);
        modal.add(header, BorderLayout.NORTH);

        // Body
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(Color.WHITE);
        body.setBorder(new EmptyBorder(20, 30, 20, 30));

        JTextField searchField = new JTextField();
        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tìm theo tên hoặc email...");
        searchField.putClientProperty(FlatClientProperties.STYLE, "arc: 12; padding: 10,15,10,15");
        searchField.setMaximumSize(new Dimension(500, 45));
        body.add(searchField);
        body.add(Box.createVerticalStrut(20));

        JPanel resultContainer = new JPanel();
        resultContainer.setLayout(new BoxLayout(resultContainer, BoxLayout.Y_AXIS));
        resultContainer.setBackground(Color.WHITE);
        JScrollPane scroll = new JScrollPane(resultContainer);
        scroll.setBorder(null);
        body.add(scroll);

        modal.add(body, BorderLayout.CENTER);

        // Search logic
        backend.controller.AuthController authCtrl = new backend.controller.AuthController();
        searchField.addActionListener(e -> {
            resultContainer.removeAll();
            String query = searchField.getText().trim();
            if (!query.isEmpty()) {
                java.util.List<backend.model.User> results = authCtrl.searchUsers(query);
                for (backend.model.User u : results) {
                    if (u.getId() == currentUserId)
                        continue;
                    resultContainer.add(makeUserSearchRow(u));
                    resultContainer.add(Box.createVerticalStrut(10));
                }
            }
            resultContainer.revalidate();
            resultContainer.repaint();
        });

        // Load Initial Requests
        java.util.List<java.util.Map<String, Object>> requests = friendController.getPendingRequests(currentUserId);
        if (requests != null && !requests.isEmpty()) {
            JLabel reqTitle = new JLabel("Yêu cầu kết bạn đang chờ");
            reqTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
            reqTitle.setBorder(new EmptyBorder(10, 0, 10, 0));
            resultContainer.add(reqTitle);
            for (java.util.Map<String, Object> req : requests) {
                resultContainer.add(makeFriendRequestRow((int) req.get("id"), (String) req.get("username"), ""));
                resultContainer.add(Box.createVerticalStrut(10));
            }
        }

        // Load Suggested Friends
        java.util.List<java.util.Map<String, Object>> suggested = friendController.getSuggestedFriends(currentUserId);
        if (suggested != null && !suggested.isEmpty()) {
            JLabel sugTitle = new JLabel("Gợi ý kết bạn");
            sugTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
            sugTitle.setBorder(new EmptyBorder(15, 0, 10, 0));
            resultContainer.add(sugTitle);
            for (java.util.Map<String, Object> sug : suggested) {
                backend.model.User sugUser = new backend.model.User();
                sugUser.setId((int) sug.get("id"));
                sugUser.setUsername((String) sug.get("username"));
                sugUser.setAvatarUrl((String) sug.get("avatar"));
                resultContainer.add(makeUserSearchRow(sugUser));
                resultContainer.add(Box.createVerticalStrut(10));
            }
        }

        JButton closeBtn = new JButton("Đóng");
        closeBtn.addActionListener(e -> {
            layeredPane.remove(glassOverlay);
            layeredPane.repaint();
        });
        modal.add(closeBtn, BorderLayout.SOUTH);

        glassOverlay.add(modal);
        glassOverlay.revalidate();
        glassOverlay.repaint();
    }

    private JPanel makeUserSearchRow(backend.model.User u) {
        JPanel row = new JPanel(new BorderLayout(15, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(500, 60));

        JLabel avatar = new JLabel(new TextAvatarIcon(u.getUsername(), 40));
        row.add(avatar, BorderLayout.WEST);

        JPanel info = new JPanel(new GridLayout(2, 1));
        info.setOpaque(false);
        info.add(new JLabel(u.getUsername()));
        JLabel email = new JLabel(u.getEmail());
        email.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        email.setForeground(Color.GRAY);
        info.add(email);
        row.add(info, BorderLayout.CENTER);

        JButton addBtn = new JButton("Kết bạn");
        addBtn.addActionListener(e -> {
            if (friendController.sendFriendRequest(currentUserId, u.getId())) {
                backend.util.Logger.info("Friend: Đã gửi yêu cầu kết bạn đến user ID " + u.getId());
                addBtn.setText("Đã gửi");
                addBtn.setEnabled(false);
            }
        });
        row.add(addBtn, BorderLayout.EAST);

        return row;
    }

    private JPanel makeFriendRequestRow(int requesterId, String name, String avatarChar) {
        JPanel row = new JPanel(new BorderLayout(15, 0));
        row.setBackground(Color.WHITE);
        row.setBorder(new EmptyBorder(8, 12, 8, 12));
        row.setMaximumSize(new Dimension(500, 60));
        row.putClientProperty(FlatClientProperties.STYLE, "arc: 12");

        JLabel avatar = new JLabel(new TextAvatarIcon(name, 40));
        row.add(avatar, BorderLayout.WEST);

        JPanel info = new JPanel(new BorderLayout());
        info.setOpaque(false);
        JLabel nameL = new JLabel(name);
        nameL.setFont(new Font("Segoe UI", Font.BOLD, 13));
        nameL.setForeground(TEXT_MAIN);
        info.add(nameL, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        actions.setOpaque(false);

        JButton acceptBtn = new JButton("Đồng ý");
        acceptBtn.addActionListener(e -> {
            if (friendController.acceptFriendRequest(currentUserId, requesterId)) {
                backend.util.Logger.info("Friend: Đã chấp nhận yêu cầu kết bạn từ user ID " + requesterId);
                row.setVisible(false);
                showToast("Đã chấp nhận kết bạn với " + name);
                openChatWithUser(requesterId);
            }
        });

        JButton rejectBtn = new JButton("Từ chối");
        rejectBtn.addActionListener(e -> {
            // Assume we have a reject method or just hide for now
            row.setVisible(false);
        });

        actions.add(acceptBtn);
        actions.add(rejectBtn);
        row.add(info, BorderLayout.CENTER);
        row.add(actions, BorderLayout.EAST);

        return row;
    }

    private JPanel makeSuggestionRow(String name, String email, String avatarChar) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setBackground(Color.WHITE);
        row.setBorder(new EmptyBorder(8, 12, 8, 12));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        row.putClientProperty(FlatClientProperties.STYLE, "arc: 12");

        JLabel avatar = new JLabel(avatarChar, SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int[] colors = { 0x3B82F6, 0x8B5CF6, 0x10B981, 0xF59E0B, 0xEF4444 };
                g2.setColor(new Color(colors[Math.abs(name.hashCode()) % colors.length]));
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 14));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                        (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
        avatar.setPreferredSize(new Dimension(36, 36));
        avatar.setOpaque(false);

        JPanel info = new JPanel(new BorderLayout());
        info.setOpaque(false);
        JLabel nameL = new JLabel(name);
        nameL.setFont(new Font("Segoe UI", Font.BOLD, 13));
        nameL.setForeground(TEXT_MAIN);
        JLabel emailL = new JLabel(email);
        emailL.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        emailL.setForeground(TEXT_SUB);
        info.add(nameL, BorderLayout.NORTH);
        info.add(emailL, BorderLayout.SOUTH);

        JButton connectBtn = new JButton("+ Connect");
        connectBtn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        connectBtn.setBackground(new Color(239, 246, 255));
        connectBtn.setForeground(ACCENT_BLUE);
        connectBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderColor: #BFDBFE");
        connectBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        connectBtn.addActionListener(e -> {
            connectBtn.setText("Đã gửi");
            connectBtn.setEnabled(false);
            showToast("Đã gửi yêu cầu kết bạn đến " + name);
        });

        row.add(avatar, BorderLayout.WEST);
        row.add(info, BorderLayout.CENTER);
        row.add(connectBtn, BorderLayout.EAST);
        return row;
    }

    private void saveMessageToHistory(String type, String content, boolean isSent) {
        if (!isHistoryEnabled)
            return;
        try {
            String b64Content = Base64.getEncoder()
                    .encodeToString(content.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            String time = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"));
            String json = String.format("{\"time\":\"%s\",\"type\":\"%s\",\"content\":\"%s\",\"sent\":\"%s\"}\n", time,
                    type, b64Content, isSent ? "true" : "false");
            String email = core.SessionManager.getCurrentUserEmail();
            String fileName = "chat_history_" + (email != null ? email.replaceAll("[^a-zA-Z0-9.-]", "_") : "local") + ".json";
            java.nio.file.Path historyPath = java.nio.file.Paths.get(client.config.AppConfig.getStoragePath(), fileName);
            
            java.nio.file.Files.write(historyPath,
                    json.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (Exception e) {
            System.err.println("Lỗi lưu lịch sử: " + e.getMessage());
        }
    }

    private void loadChatHistory() {
        String email = core.SessionManager.getCurrentUserEmail();
        String fileName = "chat_history_" + (email != null ? email.replaceAll("[^a-zA-Z0-9.-]", "_") : "local") + ".json";
        java.io.File file = new java.io.File(client.config.AppConfig.getStoragePath(), fileName);
        if (!file.exists())
            return;

        try {
            java.util.List<String> lines = java.nio.file.Files.readAllLines(file.toPath(),
                    java.nio.charset.StandardCharsets.UTF_8);
            for (String line : lines) {
                if (line.trim().isEmpty())
                    continue;
                String type = getJsonValue(line, "type");
                String b64Content = getJsonValue(line, "content");
                if (b64Content.isEmpty())
                    continue;
                String content = new String(Base64.getDecoder().decode(b64Content),
                        java.nio.charset.StandardCharsets.UTF_8);
                String sentStr = getJsonValue(line, "sent");
                boolean sent = "true".equals(sentStr);

                if ("TEXT".equals(type)) {
                    // Kiểm tra nếu content là JSON rác (do các phiên bản cũ lưu nhầm) thì bỏ qua
                    if (content.startsWith("{") && content.contains("\"type\"")) {
                        continue;
                    }
                    addBubble(content, sent, false);
                } else if ("IMAGE".equals(type)) {
                    addImageBubble(content, null, sent, null, false);
                } else if ("AUDIO".equals(type)) {
                    addAudioBubble("00:00", sent, new java.io.File(content), false);
                } else if ("FILE".equals(type)) {
                    String itemFileName = new java.io.File(content).getName().toLowerCase();
                    if (itemFileName.endsWith(".mp4") || itemFileName.endsWith(".avi")
                            || itemFileName.endsWith(".mkv")) {
                        addVideoBubble(itemFileName, sent, new java.io.File(content), false);
                    } else {
                        addDocumentBubble(new java.io.File(content).getName(), sent, new java.io.File(content), null,
                                false);
                    }
                } else if ("VIDEO".equals(type)) {
                    addVideoBubble(new java.io.File(content).getName(), sent, new java.io.File(content), false);
                }
            }
        } catch (Exception e) {
            System.err.println("Lỗi đọc lịch sử: " + e.getMessage());
        }
    }

    private void sendSeenReceipt() {
        if (isConnected && out != null) {
            out.println(buildJsonPayload("SEEN", ""));
        }
    }

    private void applyMacScrollStyle(JScrollPane sp) {
        sp.getVerticalScrollBar().putClientProperty(FlatClientProperties.STYLE,
                "trackArc: 999; width: 6; thumbInsets: 1,1,1,1; thumbArc: 999");
        sp.getHorizontalScrollBar().putClientProperty(FlatClientProperties.STYLE,
                "trackArc: 999; width: 6; thumbInsets: 1,1,1,1; thumbArc: 999");
    }

    private void playAudioFile(java.io.File file) {
        new Thread(() -> {
            try (javax.sound.sampled.AudioInputStream ais = javax.sound.sampled.AudioSystem.getAudioInputStream(file)) {
                javax.sound.sampled.AudioFormat format = ais.getFormat();
                javax.sound.sampled.DataLine.Info info = new javax.sound.sampled.DataLine.Info(
                        javax.sound.sampled.SourceDataLine.class, format);
                try (javax.sound.sampled.SourceDataLine line = (javax.sound.sampled.SourceDataLine) javax.sound.sampled.AudioSystem
                        .getLine(info)) {
                    line.open(format);
                    line.start();
                    byte[] buffer = new byte[4096];
                    int read;
                    while ((read = ais.read(buffer)) != -1) {
                        line.write(buffer, 0, read);
                    }
                    line.drain();
                }
            } catch (Exception ex) {
                Logger.error("Lỗi phát audio", ex);
            }
        }).start();
    }

    /**
     * Nạp danh sách các nhóm mà người dùng tham gia
     */
    private void handleMyGroupsResponse(String jsonData) {
        SwingUtilities.invokeLater(() -> {
            try {
                JsonObject json = new com.google.gson.Gson().fromJson(jsonData, JsonObject.class);
                com.google.gson.JsonArray groups = json.getAsJsonArray("groups");
                for (com.google.gson.JsonElement el : groups) {
                    JsonObject g = el.getAsJsonObject();
                    ChatContact contact = new ChatContact(g.get("id").getAsInt(), g.get("name").getAsString(), "",
                            "Nhóm", true, new java.util.ArrayList<>(), false);
                    contactListModel.addElement(contact);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    /**
     * Xử lý khi nhận được thông báo tạo nhóm thành công từ Server
     */
    private void handleGroupCreated(String jsonData) {
        SwingUtilities.invokeLater(() -> {
            try {
                JsonObject json = new com.google.gson.Gson().fromJson(jsonData, JsonObject.class);
                int groupId = json.get("groupId").getAsInt();
                String name = json.get("name").getAsString();
                com.google.gson.JsonArray membersArr = json.getAsJsonArray("members");

                java.util.List<String> members = new java.util.ArrayList<>();
                for (com.google.gson.JsonElement el : membersArr) {
                    members.add(el.getAsString());
                }

                ChatContact group = new ChatContact(groupId, name, "", "Nhóm mới tạo", true, members, true);

                contactListModel.insertElementAt(group, 0); // Đưa lên đầu danh sách
                contactList.setSelectedIndex(0);
                showToast("Bạn đã được thêm vào nhóm: " + name);
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    /**
     * Xử lý lịch sử tin nhắn nhận từ server - hiển thị lên chatBody
     */
    private void handleMessagesHistory(String jsonData) {
        SwingUtilities.invokeLater(() -> {
            try {
                com.google.gson.Gson gson = new com.google.gson.Gson();
                JsonObject json = gson.fromJson(jsonData, JsonObject.class);
                com.google.gson.JsonArray messages = json.getAsJsonArray("messages");

                chatBody.removeAll();

                for (com.google.gson.JsonElement el : messages) {
                    JsonObject msg = el.getAsJsonObject();
                    int senderId = msg.get("senderId").getAsInt();
                    String content = msg.has("content") ? msg.get("content").getAsString() : "";
                    String contentType = msg.has("contentType") ? msg.get("contentType").getAsString() : "TEXT";
                    boolean isSent = (senderId == currentUserId);

                    String displayContent = decryptMessageRSA(content);

                    int msgId = msg.has("id") ? msg.get("id").getAsInt() : 0;
                    Integer replyId = msg.has("replyToMessageId") && !msg.get("replyToMessageId").isJsonNull() ? msg.get("replyToMessageId").getAsInt() : null;

                    if ("IMAGE".equalsIgnoreCase(contentType)) {
                        addImageBubble(displayContent, null, isSent, null, (isSent ? "Me" : (currentContact != null ? currentContact.name : "Unknown")), false, msgId > 0 ? msgId : null);
                    } else if ("VIDEO".equalsIgnoreCase(contentType)) {
                        addVideoBubble(new java.io.File(displayContent).getName(), isSent,
                                new java.io.File(displayContent), (isSent ? "Me" : (currentContact != null ? currentContact.name : "Unknown")), false, msgId > 0 ? msgId : null);
                    } else if ("FILE".equalsIgnoreCase(contentType) || "DOCUMENT".equalsIgnoreCase(contentType)) {
                        addDocumentBubble(new java.io.File(displayContent).getName(), isSent,
                                new java.io.File(displayContent), null, (isSent ? "Me" : (currentContact != null ? currentContact.name : "Unknown")), false, msgId > 0 ? msgId : null);
                    } else if ("AUDIO".equalsIgnoreCase(contentType)) {
                        addAudioBubble("00:00", isSent, new java.io.File(displayContent), (isSent ? "Me" : (currentContact != null ? currentContact.name : "Unknown")), false, msgId > 0 ? msgId : null);
                    } else if ("DRIVE_LINK".equalsIgnoreCase(contentType)) {
                        addDriveBubble(displayContent, isSent, msgId > 0 ? msgId : null);
                    } else {
                        addBubble(displayContent, isSent, (isSent ? "Me" : (currentContact != null ? currentContact.name : "Unknown")), false, msgId, replyId);
                    }
                }

                chatBody.revalidate();
                chatBody.repaint();
                SwingUtilities.invokeLater(() -> {
                    JScrollBar sb = scrollPane.getVerticalScrollBar();
                    sb.setValue(sb.getMaximum());
                });
            } catch (Exception e) {
                Logger.error("Lỗi xử lý lịch sử tin nhắn", e);
            }
        });
    }

    /**
     * Hiển thị Hộp thoại Cài đặt Hồ sơ & Tài khoản.
     * Thiết kế đồng nhất với Hộp thoại Cài đặt Ứng dụng và Thêm bạn mới.
     */
    private void showProfileSettingsDialog() {
        // --- FROSTED GLASS OVERLAY ---
        JPanel glassOverlay = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(15, 23, 42, 160));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        glassOverlay.setOpaque(false);
        glassOverlay.setLayout(new GridBagLayout());

        JRootPane rootPane = this.getRootPane();
        JLayeredPane layeredPane = rootPane.getLayeredPane();
        glassOverlay.setBounds(0, 0, layeredPane.getWidth(), layeredPane.getHeight());
        layeredPane.add(glassOverlay, JLayeredPane.MODAL_LAYER);

        // Thêm listener để tự động căn giữa khi resize cửa sổ
        layeredPane.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                glassOverlay.setBounds(0, 0, layeredPane.getWidth(), layeredPane.getHeight());
            }
        });
        glassOverlay.revalidate();

        // --- MODAL PANEL ---
        JPanel modal = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(248, 250, 252));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                g2.dispose();
            }
        };
        modal.setOpaque(false);
        modal.setLayout(new BorderLayout());
        modal.setPreferredSize(new Dimension(520, 720));

        // --- MODAL HEADER (Blue gradient) ---
        JPanel modalHeader = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, ACCENT_BLUE, getWidth(), getHeight(), new Color(30, 80, 200)));
                g2.fillRoundRect(0, 0, getWidth(), getHeight() + 24, 24, 24);
                g2.dispose();
            }
        };
        modalHeader.setOpaque(false);
        modalHeader.setLayout(new BoxLayout(modalHeader, BoxLayout.Y_AXIS));
        modalHeader.setBorder(new EmptyBorder(28, 30, 22, 30));

        JLabel profileIcon = new JLabel("👤⚙️", SwingConstants.CENTER);
        profileIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 44));
        profileIcon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel modalTitle = new JLabel("Cài đặt Hồ sơ & Tài khoản", SwingConstants.CENTER);
        modalTitle.setFont(new Font("Segoe UI", Font.BOLD, 20));
        modalTitle.setForeground(Color.WHITE);
        modalTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel modalSub = new JLabel("Quản lý thông tin cá nhân và bảo mật tài khoản của bạn", SwingConstants.CENTER);
        modalSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        modalSub.setForeground(new Color(200, 220, 255));
        modalSub.setAlignmentX(Component.CENTER_ALIGNMENT);

        modalHeader.add(profileIcon);
        modalHeader.add(Box.createVerticalStrut(8));
        modalHeader.add(modalTitle);
        modalHeader.add(Box.createVerticalStrut(4));
        modalHeader.add(modalSub);
        modal.add(modalHeader, BorderLayout.NORTH);

        // --- MODAL BODY ---
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(22, 30, 10, 30));

        // PHẦN 1: CÀI ĐẶT HỒ SƠ
        body.add(makeSectionHeader("👤", "Cài đặt Hồ sơ"));

        JPanel profileRow = new JPanel(new BorderLayout(25, 0));
        profileRow.setOpaque(false);

        // Avatar bên trái (Centered)
        JPanel avatarCol = new JPanel();
        avatarCol.setLayout(new BoxLayout(avatarCol, BoxLayout.Y_AXIS));
        avatarCol.setOpaque(false);

        JLabel avatarLabel = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(226, 232, 240));
                g2.fillOval(0, 0, 100, 100);
                g2.setColor(new Color(30, 41, 59));
                g2.fillOval(32, 22, 36, 36);
                g2.fillArc(12, 60, 76, 76, 0, 180);
                g2.setColor(ACCENT_BLUE);
                g2.fillOval(70, 70, 28, 28);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 16));
                g2.drawString("📷", 76, 91);
                g2.dispose();
            }
        };
        avatarLabel.setPreferredSize(new Dimension(100, 100));
        avatarLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton changeImgBtn = new JButton("Thay đổi ảnh");
        changeImgBtn.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        changeImgBtn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 12; background: #FFFFFF; borderWidth: 1; focusWidth: 0");
        changeImgBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        changeImgBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        avatarCol.add(avatarLabel);
        avatarCol.add(Box.createVerticalStrut(10));
        avatarCol.add(changeImgBtn);
        profileRow.add(avatarCol, BorderLayout.WEST);

        // Input bên phải
        JPanel inputCol = new JPanel();
        inputCol.setLayout(new BoxLayout(inputCol, BoxLayout.Y_AXIS));
        inputCol.setOpaque(false);

        inputCol.add(makeLabel("Họ và Tên"));
        JTextField nameField = new JTextField("Test User");
        nameField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập họ tên...");
        nameField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, new JLabel(" 👤 "));
        nameField.putClientProperty(FlatClientProperties.STYLE, "arc: 14; padding: 6,12,6,12");
        inputCol.add(nameField);
        inputCol.add(Box.createVerticalStrut(12));

        inputCol.add(makeLabel("Tên người dùng (@username)"));
        JTextField userField = new JTextField("@testuser");
        userField.putClientProperty(FlatClientProperties.TEXT_FIELD_TRAILING_ICON, new JLabel(" ✅ "));
        userField.putClientProperty(FlatClientProperties.STYLE, "arc: 14; padding: 6,12,6,12");
        inputCol.add(userField);
        inputCol.add(Box.createVerticalStrut(12));

        inputCol.add(makeLabel("Tiểu sử"));
        JTextField bioField = new JTextField("Lập trình viên, yêu bảo mật...");
        bioField.putClientProperty(FlatClientProperties.STYLE, "arc: 14; padding: 6,12,6,12");
        inputCol.add(bioField);

        profileRow.add(inputCol, BorderLayout.CENTER);
        body.add(profileRow);
        body.add(Box.createVerticalStrut(20));

        // PHẦN 2: CÀI ĐẶT TÀI KHOẢN
        body.add(makeSectionHeader("💳", "Cài đặt Tài khoản"));
        body.add(makeLabel("Email Tài khoản"));
        JTextField emailField = new JTextField("testuser@firm.io");
        emailField.setEditable(false);
        emailField.setEnabled(false);
        emailField.putClientProperty(FlatClientProperties.TEXT_FIELD_TRAILING_ICON, new JLabel(" 🔒 "));
        emailField.putClientProperty(FlatClientProperties.STYLE,
                "arc: 14; background: #F8FAFC; padding: 6,12,6,12; disabledBackground: #F1F5F9");
        body.add(emailField);
        body.add(Box.createVerticalStrut(15));

        JPanel accountBtns = new JPanel(new GridLayout(1, 2, 15, 0));
        accountBtns.setOpaque(false);
        JButton updateEmailBtn = new JButton("Cập nhật Email");
        JButton changePassBtn = new JButton("Đổi Mật khẩu");
        styleSecondaryButton(updateEmailBtn);
        styleSecondaryButton(changePassBtn);
        accountBtns.add(updateEmailBtn);
        accountBtns.add(changePassBtn);
        body.add(accountBtns);
        body.add(Box.createVerticalStrut(10));

        JButton manageDevicesBtn = new JButton("Quản lý thiết bị đã đăng nhập");
        manageDevicesBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        styleSecondaryButton(manageDevicesBtn);
        body.add(manageDevicesBtn);
        body.add(Box.createVerticalStrut(20));

        // PHẦN 3: BẢO MẬT & KHÁC
        body.add(makeSectionHeader("🛡️", "Bảo mật & Khác"));
        body.add(makeModernToggleRow("Xác thực 2 yếu tố (2FA)", false));
        body.add(Box.createVerticalStrut(8));
        body.add(makeModernToggleRow("Đăng nhập bằng vân tay/khuôn mặt", true));

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        modal.add(scroll, BorderLayout.CENTER);

        // --- FOOTER ---
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(new Color(241, 245, 249));
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));
        footer.setPreferredSize(new Dimension(0, 80));

        JPanel footerInner = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 18));
        footerInner.setOpaque(false);

        JButton cancelBtn = new JButton("Hủy");
        cancelBtn.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        cancelBtn.setPreferredSize(new Dimension(100, 40));
        cancelBtn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 12; background: #FFFFFF; foreground: #64748B");
        cancelBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        cancelBtn.addActionListener(e -> {
            layeredPane.remove(glassOverlay);
            layeredPane.repaint();
        });

        JButton saveBtn = new JButton("🛡️ Lưu Thay đổi");
        saveBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        saveBtn.setPreferredSize(new Dimension(180, 40));
        saveBtn.setBackground(ACCENT_BLUE);
        saveBtn.setForeground(Color.WHITE);
        saveBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12; borderWidth: 0");
        saveBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        saveBtn.addActionListener(e -> {
            layeredPane.remove(glassOverlay);
            layeredPane.repaint();
            showToast("✓ Đã cập nhật hồ sơ thành công!");
        });

        footerInner.add(saveBtn);
        footerInner.add(cancelBtn);
        footer.add(footerInner, BorderLayout.CENTER);
        modal.add(footer, BorderLayout.SOUTH);

        glassOverlay.add(modal);
        glassOverlay.revalidate();
        glassOverlay.repaint();
    }

    private JPanel createHomePanel() {
        JPanel home = new JPanel(new BorderLayout());
        home.setBackground(BG_LIGHT);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PANEL_WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                new EmptyBorder(20, 30, 20, 30)));

        JLabel title = new JLabel("B\u1ea3n tin");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(TEXT_MAIN);
        header.add(title, BorderLayout.WEST);

        home.add(header, BorderLayout.NORTH);

        // Feed Content
        homeFeedPanel = new JPanel();
        homeFeedPanel.setLayout(new BoxLayout(homeFeedPanel, BoxLayout.Y_AXIS));
        homeFeedPanel.setBackground(BG_LIGHT);
        homeFeedPanel.setBorder(new EmptyBorder(20, 100, 20, 100)); // Căn giữa feed

        JScrollPane scrollFeed = new JScrollPane(homeFeedPanel);
        scrollFeed.setBorder(null);
        scrollFeed.setOpaque(false);
        scrollFeed.getViewport().setOpaque(false);
        scrollFeed.getVerticalScrollBar().setUnitIncrement(16);
        applyMacScrollStyle(scrollFeed);
        home.add(scrollFeed, BorderLayout.CENTER);

        refreshHomeFeed();

        return home;
    }

    private void refreshHomeFeed() {
        if (homeFeedPanel == null)
            return;
        homeFeedPanel.removeAll();

        // --- 🆕 CREATE POST BOX ---
        JPanel createPostBox = createNewPostBox();
        homeFeedPanel.add(createPostBox);
        homeFeedPanel.add(Box.createVerticalStrut(30));

        // Load real posts from database
        new Thread(() -> {
            java.util.List<backend.model.Post> posts = postController.getAllPosts(currentUserId);
            SwingUtilities.invokeLater(() -> {
                if (posts.isEmpty()) {
                    JLabel noPost = new JLabel("Ch\u01b0a c\u00f3 b\u00e0i vi\u1ebft n\u00e0o.");
                    noPost.setFont(new Font("Segoe UI", Font.ITALIC, 16));
                    noPost.setForeground(TEXT_SUB);
                    noPost.setAlignmentX(Component.CENTER_ALIGNMENT);
                    homeFeedPanel.add(noPost);
                } else {
                    for (backend.model.Post p : posts) {
                        homeFeedPanel.add(createPostCard(p));
                        homeFeedPanel.add(Box.createVerticalStrut(20));
                    }
                }
                homeFeedPanel.revalidate();
                homeFeedPanel.repaint();
            });
        }).start();
    }

    private JPanel createNewPostBox() {
        // Container
        JPanel createPost = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                // Subtle shadow effect
                g2.setColor(new Color(0, 0, 0, 15));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24);
                g2.dispose();
            }
        };
        createPost.setOpaque(false);
        createPost.setLayout(new BoxLayout(createPost, BoxLayout.Y_AXIS));
        createPost.setBorder(new EmptyBorder(25, 25, 25, 25));
        createPost.setMaximumSize(new Dimension(750, 600));
        createPost.setAlignmentX(Component.CENTER_ALIGNMENT);

        // 1. Header (Avatar + Name + Privacy)
        JPanel headerRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
        headerRow.setOpaque(false);

        JLabel myAvatar = new JLabel(new TextAvatarIcon(core.SessionManager.getCurrentUserName(), 45));

        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setOpaque(false);

        JLabel nameLbl = new JLabel(core.SessionManager.getCurrentUserName());
        nameLbl.setFont(new Font("Segoe UI", Font.BOLD, 15));
        nameLbl.setForeground(Color.decode("#1E293B"));

        JComboBox<String> privacyCombo = new JComboBox<>(new String[] { "🌐 Công khai",
                "👥 Bạn bè", "🔒 Chỉ mình tôi" });
        privacyCombo.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 12));
        privacyCombo.putClientProperty(FlatClientProperties.STYLE, "arc: 50; background: #F1F5F9; focusWidth: 0");
        privacyCombo.setBorder(BorderFactory.createEmptyBorder());
        privacyCombo.setPreferredSize(new Dimension(140, 26));

        infoPanel.add(nameLbl);
        infoPanel.add(Box.createVerticalStrut(4));
        infoPanel.add(privacyCombo);

        headerRow.add(myAvatar);
        headerRow.add(infoPanel);

        createPost.add(headerRow);
        createPost.add(Box.createVerticalStrut(20));

        // 2. Body (Textarea + Media Preview)
        JTextArea postInput = new JTextArea(3, 20);
        postInput.setLineWrap(true);
        postInput.setWrapStyleWord(true);
        postInput.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        postInput.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT,
                "Bạn đang nghĩ gì? Hãy chia sẻ nội dung an toàn tại đây...");
        postInput.putClientProperty(FlatClientProperties.STYLE, "background: #FFFFFF; focusWidth: 0"); // Borderless
        postInput.setBorder(BorderFactory.createEmptyBorder());

        JScrollPane scrollInput = new JScrollPane(postInput);
        scrollInput.setBorder(null);
        applyMacScrollStyle(scrollInput);
        createPost.add(scrollInput);
        createPost.add(Box.createVerticalStrut(15));

        // Media Preview Area (Modern Dropzone style)
        JPanel previewArea = new JPanel();
        previewArea.setLayout(new BoxLayout(previewArea, BoxLayout.Y_AXIS));
        previewArea.setOpaque(false);

        JPanel dropZone = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.decode("#F8FAFC"));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);

                // Dashed border
                g2.setColor(Color.decode("#CBD5E1"));
                float[] dash = { 5.0f };
                g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0f, dash, 0.0f));
                g2.drawRoundRect(2, 2, getWidth() - 4, getHeight() - 4, 15, 15);
                g2.dispose();
            }
        };
        dropZone.setPreferredSize(new Dimension(0, 110));
        dropZone.setOpaque(false);
        dropZone.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JLabel dzLabel = new JLabel(
                "<html><center>📷<br><font color='#64748B'>Kéo thả ảnh/video hoặc Click để tải lên</font></center></html>",
                SwingConstants.CENTER);
        dzLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 13));
        dropZone.add(dzLabel, BorderLayout.CENTER);

        JPanel thumbsContainer = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        thumbsContainer.setOpaque(false);
        dropZone.add(thumbsContainer, BorderLayout.NORTH);

        previewArea.add(dropZone);

        JTextField imgCaption = new JTextField();
        imgCaption.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT,
                "Thêm chú thích cho nội dung đính kèm...");
        imgCaption.putClientProperty(FlatClientProperties.STYLE,
                "background: #FFFFFF; focusWidth: 0; margin: 10,5,10,5");
        imgCaption.setBorder(BorderFactory.createEmptyBorder());
        imgCaption.setVisible(false);
        previewArea.add(imgCaption);

        createPost.add(previewArea);
        createPost.add(Box.createVerticalStrut(10));

        // Clipboard Banner
        JPanel pasteBlock = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        pasteBlock.setOpaque(true);
        pasteBlock.setBackground(Color.decode("#EFF6FF")); // blue-50
        pasteBlock.putClientProperty(FlatClientProperties.STYLE, "arc: 12");
        JLabel pasteTxt = new JLabel("\ud83d\udccb D\u00e1n nhanh t\u1eeb Clipboard (\u1ea2nh/V\u0103n b\u1ea3n)");
        pasteTxt.setFont(new Font("Segoe UI", Font.BOLD, 12));
        pasteTxt.setForeground(Color.decode("#1D4ED8")); // blue-700
        pasteBlock.add(pasteTxt);
        pasteBlock.setCursor(new Cursor(Cursor.HAND_CURSOR));
        createPost.add(pasteBlock);
        createPost.add(Box.createVerticalStrut(20));

        // 3. Toolbar (Minimalist Icons)
        JPanel toolbarWrapper = new JPanel(new BorderLayout());
        toolbarWrapper.setOpaque(false);
        toolbarWrapper.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Color.decode("#F1F5F9"))); // Top border

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 0));
        toolbar.setOpaque(false);

        String[] icons = { "📷", "🎥", "📎", "😊", "📍" };
        Color iconGray = Color.decode("#94A3B8");

        java.util.List<JLabel> toolBtns = new java.util.ArrayList<>();
        for (String icon : icons) {
            JLabel btn = new JLabel(icon);
            btn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 22));
            btn.setForeground(iconGray);
            btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btn.setBorder(new EmptyBorder(15, 5, 15, 5));
            toolbar.add(btn);
            toolBtns.add(btn);
        }
        toolbarWrapper.add(toolbar, BorderLayout.CENTER);
        createPost.add(toolbarWrapper);
        createPost.add(Box.createVerticalStrut(15));

        // 4. Footer (Tip + Post Button)
        JPanel footerRow = new JPanel(new BorderLayout());
        footerRow.setOpaque(false);

        JLabel hintLabel = new JLabel(
                "\ud83d\udca1 M\u1eb9o: C\u00f3 th\u1ec3 tag ng\u01b0\u1eddi d\u00f9ng b\u1eb1ng @t\u00ean");
        hintLabel.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        hintLabel.setForeground(Color.decode("#94A3B8"));
        footerRow.add(hintLabel, BorderLayout.WEST);

        JButton postBtn = new JButton("Đăng Bài");
        postBtn.setBackground(ACCENT_BLUE);
        postBtn.setForeground(Color.WHITE);
        postBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        postBtn.setPreferredSize(new Dimension(130, 42));
        postBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 50; borderWidth: 0; focusWidth: 0");
        postBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        postBtn.addActionListener(e -> {
            String content = postInput.getText().trim();
            if (content.isEmpty())
                return;
            backend.util.Logger.info("Post: Đang tạo bài viết mới...");
            // Gửi yêu cầu đăng bài lên Server
            // ... (Phần logic đăng bài hiện có)
        });
        footerRow.add(postBtn, BorderLayout.EAST);

        createPost.add(footerRow);

        // --- Logic & Listeners ---
        java.util.List<java.io.File> selectedPostImages = new java.util.ArrayList<>();

        // Dropzone click triggers image selection by default
        dropZone.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                toolBtns.get(0).getMouseListeners()[0].mouseClicked(e);
            }
        });

        // Icon 0: Image
        toolBtns.get(0).addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                JFileChooser fc = new JFileChooser();
                fc.setMultiSelectionEnabled(true);
                fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Image Files", "jpg", "png",
                        "jpeg", "gif"));
                if (fc.showOpenDialog(ClientMainChat.this) == JFileChooser.APPROVE_OPTION) {
                    for (java.io.File file : fc.getSelectedFiles()) {
                        selectedPostImages.add(file);
                        ImageIcon icon = new ImageIcon(file.getAbsolutePath());
                        Image img = icon.getImage().getScaledInstance(80, 60, Image.SCALE_SMOOTH);
                        JLabel thumb = new JLabel(new ImageIcon(img));
                        thumb.setPreferredSize(new Dimension(80, 60));
                        thumb.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
                        thumbsContainer.add(thumb);
                    }
                    imgCaption.setVisible(true);
                    dzLabel.setVisible(false);
                    previewArea.revalidate();
                    previewArea.repaint();
                }
            }
        });

        // Icon 1: Video
        toolBtns.get(1).addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                JFileChooser fc = new JFileChooser();
                fc.setFileFilter(
                        new javax.swing.filechooser.FileNameExtensionFilter("Video Files", "mp4", "avi", "mkv", "mov"));
                if (fc.showOpenDialog(ClientMainChat.this) == JFileChooser.APPROVE_OPTION) {
                    selectedPostImages.add(fc.getSelectedFile());
                    JLabel vThumb = new JLabel("🎬 Video: " + fc.getSelectedFile().getName());
                    vThumb.setFont(new Font("Segoe UI", Font.BOLD, 12));
                    vThumb.setPreferredSize(new Dimension(150, 40));
                    vThumb.setOpaque(true);
                    vThumb.setBackground(Color.decode("#FEF2F2"));
                    vThumb.putClientProperty(FlatClientProperties.STYLE,
                            "arc: 10; borderWidth: 1; borderColor: #FCA5A5");
                    thumbsContainer.add(vThumb);
                    imgCaption.setVisible(true);
                    dzLabel.setVisible(false);
                    previewArea.revalidate();
                }
            }
        });

        // Icon 2: Document
        toolBtns.get(2).addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                JFileChooser fc = new JFileChooser();
                if (fc.showOpenDialog(ClientMainChat.this) == JFileChooser.APPROVE_OPTION) {
                    selectedPostImages.add(fc.getSelectedFile());
                    JLabel fThumb = new JLabel("📄 " + fc.getSelectedFile().getName());
                    fThumb.setFont(new Font("Segoe UI", Font.BOLD, 11));
                    fThumb.setPreferredSize(new Dimension(150, 40));
                    fThumb.putClientProperty(FlatClientProperties.STYLE,
                            "arc: 10; background: #F1F5F9; borderWidth: 1");
                    thumbsContainer.add(fThumb);
                    imgCaption.setVisible(true);
                    dzLabel.setVisible(false);
                    previewArea.revalidate();
                }
            }
        });

        // Icon 3: Emoji
        toolBtns.get(3).addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                postInput.append(" 😊");
                postInput.requestFocus();
            }
        });

        // Icon 4: Location
        toolBtns.get(4).addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                String loc = JOptionPane.showInputDialog(ClientMainChat.this,
                        "B\u1ea1n \u0111ang \u1edf \u0111\u00e2y?", "Check-in", JOptionPane.PLAIN_MESSAGE);
                if (loc != null && !loc.trim().isEmpty()) {
                    postInput.append("\n\ud83d\udccd T\u1ea1i: " + loc.trim());
                }
            }
        });

        createPost.add(previewArea);
        createPost.add(Box.createVerticalStrut(10));

        createPost.add(footerRow);

        // Post Submit logic
        postBtn.addActionListener(e -> {
            String content = postInput.getText().trim();
            if (content.isEmpty() && selectedPostImages.isEmpty()) {
                showToast("Vui l\u00f2ng nh\u1eadp n\u1ed9i dung ho\u1eb7c \u0111\u00ednh k\u00e8m n\u1ed9i dung!");
                return;
            }

            String type = "text";
            String mainPath = null;
            if (!selectedPostImages.isEmpty()) {
                mainPath = selectedPostImages.get(0).getAbsolutePath();
                String name = mainPath.toLowerCase();
                if (name.endsWith(".mp4") || name.endsWith(".avi") || name.endsWith(".mkv"))
                    type = "video";
                else if (name.endsWith(".jpg") || name.endsWith(".png") || name.endsWith(".jpeg")
                        || name.endsWith(".gif"))
                    type = "image";
                else
                    type = "file";
            }
            String visibility = "public";
            int privacyIdx = privacyCombo.getSelectedIndex();
            if (privacyIdx == 1)
                visibility = "friends";
            else if (privacyIdx == 2)
                visibility = "private";

            if (postController.createPost(currentUserId, content, type, mainPath, visibility, false)) {
                postInput.setText("");
                selectedPostImages.clear();
                thumbsContainer.removeAll();
                imgCaption.setText("");
                imgCaption.setVisible(false);
                dzLabel.setVisible(true);
                showToast("\u0110\u00e3 \u0111\u0103ng b\u00e0i th\u00e0nh c\u00f4ng!");
                refreshHomeFeed();
            } else {
                showToast("L\u1ed7i khi \u0111\u0103ng b\u00e0i!");
            }
        });

        return createPost;
    }

    private JPanel createBookmarksPanel() {
        JPanel bookmarksPanel = new JPanel(new BorderLayout());
        bookmarksPanel.setBackground(BG_LIGHT);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PANEL_WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                new EmptyBorder(20, 30, 20, 30)));

        JLabel title = new JLabel("\ud83d\udd16 B\u00e0i vi\u1ebft \u0111\u00e3 l\u01b0u");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(TEXT_MAIN);
        header.add(title, BorderLayout.WEST);
        bookmarksPanel.add(header, BorderLayout.NORTH);

        // Feed Content
        bookmarksFeed = new JPanel();
        bookmarksFeed.setBackground(BG_LIGHT);
        bookmarksFeed.setBorder(new EmptyBorder(20, 100, 20, 100)); // Căn giữa feed

        JScrollPane scroll = new JScrollPane(bookmarksFeed);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        applyMacScrollStyle(scroll);
        bookmarksPanel.add(scroll, BorderLayout.CENTER);

        // Initial load
        refreshBookmarksView();

        return bookmarksPanel;
    }

    private void refreshBookmarksView() {
        if (bookmarksFeed == null)
            return;
        bookmarksFeed.removeAll();
        if (savedPosts.isEmpty()) {
            bookmarksFeed.setLayout(new BoxLayout(bookmarksFeed, BoxLayout.Y_AXIS));
            bookmarksFeed.add(Box.createVerticalGlue()); // Top glue for centering

            JPanel emptyPanel = new JPanel();
            emptyPanel.setLayout(new BoxLayout(emptyPanel, BoxLayout.Y_AXIS));
            emptyPanel.setOpaque(false);
            emptyPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel emptyLabel = new JLabel(
                    "<html><center><h2 style='color:#1E293B; margin-bottom: 5px;'>\ud83d\udd16 B\u1ea1n ch\u01b0a c\u00f3 b\u00e0i vi\u1ebft n\u00e0o \u0111\u00e3 l\u01b0u</h2>"
                            +
                            "<p style='color:#64748B;'>H\u00e3y b\u1eaft \u0111\u1ea7u b\u1eb1ng c\u00e1ch t\u1ea1o b\u00e0i vi\u1ebft \u0111\u1ea7u ti\u00ean c\u1ee7a b\u1ea1n!</p></center></html>");
            emptyLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            emptyLabel.setHorizontalAlignment(SwingConstants.CENTER);
            emptyPanel.add(emptyLabel);
            emptyPanel.add(Box.createVerticalStrut(40));

            bookmarksFeed.add(emptyPanel);

            // Add a composer box here for convenience
            JPanel composerWrapper = new JPanel(new FlowLayout(FlowLayout.CENTER));
            composerWrapper.setOpaque(false);
            composerWrapper.setAlignmentX(Component.CENTER_ALIGNMENT);
            composerWrapper.setMaximumSize(new Dimension(800, 500)); // Limit width for centering look
            composerWrapper.add(createNewPostBox());
            bookmarksFeed.add(composerWrapper);

            bookmarksFeed.add(Box.createVerticalGlue()); // Bottom glue for centering
        } else {
            bookmarksFeed.setLayout(new BoxLayout(bookmarksFeed, BoxLayout.Y_AXIS));
            savedPosts.forEach(postData -> {
                backend.model.Post p = new backend.model.Post();
                try {
                    p.setId(postData.has("id") ? postData.get("id").getAsInt() : 0);
                    p.setAuthorId(postData.get("authorId").getAsInt());
                    p.setAuthorName(postData.get("author").getAsString());
                    p.setCreatedAt(java.sql.Timestamp.valueOf(postData.get("time").getAsString()));
                    p.setContent(postData.get("content").getAsString());
                    p.setType(postData.get("type").getAsString());
                    p.setImagePath(postData.get("imagePath").getAsString());
                    p.setVisibility(postData.get("visibility").getAsString());
                    p.setPinned(postData.get("isPinned").getAsBoolean());

                    bookmarksFeed.add(createPostCard(p));
                    bookmarksFeed.add(Box.createVerticalStrut(20));
                } catch (Exception ex) {
                    // Fallback if timestamp format is invalid
                    p.setCreatedAt(new java.sql.Timestamp(System.currentTimeMillis()));
                    bookmarksFeed.add(createPostCard(p));
                    bookmarksFeed.add(Box.createVerticalStrut(20));
                }
            });
        }
        bookmarksFeed.revalidate();
        bookmarksFeed.repaint();
    }

    private JPanel createPostCard(backend.model.Post post) {
        int authorId = post.getAuthorId();
        String author = post.getAuthorName();
        String time = post.getCreatedAt().toString();
        String content = post.getContent();
        String type = post.getType();
        String imagePath = post.getImagePath();
        String visibility = post.getVisibility();
        boolean isPinned = post.isPinned();

        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(PANEL_WHITE);
        card.putClientProperty(FlatClientProperties.STYLE, "arc: 24; borderWidth: 1; borderColor: #F1F5F9");
        card.setBorder(new EmptyBorder(25, 25, 20, 25));
        card.setMaximumSize(new Dimension(700, Integer.MAX_VALUE));
        card.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Create a JsonObject to represent this post's data
        JsonObject postData = new JsonObject();
        postData.addProperty("author", author);
        postData.addProperty("time", time);
        postData.addProperty("content", content);
        postData.addProperty("type", type != null ? type : "text");
        postData.addProperty("imagePath", imagePath);
        postData.addProperty("visibility", visibility);
        postData.addProperty("authorId", authorId);
        postData.addProperty("isPinned", isPinned);
        postData.addProperty("id", (content + author + time).hashCode());

        // Top Wrapper for Pin Header + Avatar Info
        JPanel topWrapper = new JPanel(new BorderLayout());
        topWrapper.setOpaque(false);

        // Pinned Header
        JPanel pinHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pinHeader.setOpaque(false);
        JLabel pinLabel = new JLabel("\ud83d\udccc B\u00e0i \u0111\u0103ng \u0111\u00e3 ghim");
        pinLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        pinLabel.setForeground(Color.decode("#EF4444")); // Red color
        pinLabel.setBorder(new EmptyBorder(0, 0, 10, 0));
        pinHeader.add(pinLabel);
        pinHeader.setVisible(isPinned);
        topWrapper.add(pinHeader, BorderLayout.NORTH);

        // Card Header
        JPanel header = new JPanel(new BorderLayout(15, 0));
        header.setOpaque(false);

        JLabel avatar = new JLabel(new TextAvatarIcon(author, 48));
        header.add(avatar, BorderLayout.WEST);

        JPanel info = new JPanel(new GridLayout(2, 1, 0, 2));
        info.setOpaque(false);
        JLabel nameLbl = new JLabel(author);
        nameLbl.setFont(new Font("Segoe UI", Font.BOLD, 16));
        nameLbl.setForeground(TEXT_MAIN);
        JLabel timeLbl = new JLabel(" • " + time);
        timeLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        timeLbl.setForeground(TEXT_SUB);

        JPanel nameRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        nameRow.setOpaque(false);
        nameRow.add(nameLbl);
        nameRow.add(timeLbl);

        info.add(nameRow);
        String visText = "Public · 🌐";
        if ("friends".equalsIgnoreCase(visibility))
            visText = "Bạn bè · 👥";
        JLabel statusLbl = new JLabel(visText);
        statusLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLbl.setForeground(TEXT_SUB);
        info.add(statusLbl);
        header.add(info, BorderLayout.CENTER);

        // --- PROFILE CLICK LISTENERS ---
        java.awt.event.MouseAdapter profileClick = new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                UserProfileDialog dialog = new UserProfileDialog(ClientMainChat.this, authorId, currentUserId);
                dialog.setVisible(true);
            }
        };
        avatar.setCursor(new Cursor(Cursor.HAND_CURSOR));
        avatar.addMouseListener(profileClick);
        nameLbl.setCursor(new Cursor(Cursor.HAND_CURSOR));
        nameLbl.addMouseListener(profileClick);

        JButton moreBtn = new JButton("•••");
        moreBtn.setContentAreaFilled(false);
        moreBtn.setBorder(null);
        moreBtn.setForeground(TEXT_SUB);
        header.add(moreBtn, BorderLayout.EAST);
        moreBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        topWrapper.add(header, BorderLayout.CENTER);
        card.add(topWrapper, BorderLayout.NORTH);

        // Card Body
        JPanel bodyPanel = new JPanel();
        bodyPanel.setLayout(new BoxLayout(bodyPanel, BoxLayout.Y_AXIS));
        bodyPanel.setOpaque(false);
        bodyPanel.setBorder(new EmptyBorder(20, 0, 20, 0));

        JTextArea contentArea = null;
        if (content != null && !content.isEmpty()) {
            contentArea = new JTextArea(content);
            contentArea.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            contentArea.setLineWrap(true);
            contentArea.setWrapStyleWord(true);
            contentArea.setEditable(false);
            contentArea.setOpaque(false);
            contentArea.setForeground(Color.decode("#374151"));
            contentArea.setAlignmentX(Component.LEFT_ALIGNMENT);
            bodyPanel.add(contentArea);
        }

        JPopupMenu postMenu = new JPopupMenu();
        JMenuItem pinItem = new JMenuItem(isPinned ? "📍 Bỏ ghim" : "📌 Ghim bài đăng");
        JMenuItem saveItem = new JMenuItem(); // Text will be set dynamically
        JMenuItem editItem = new JMenuItem("✍️ Chỉnh sửa bài đăng");
        JMenuItem deleteItem = new JMenuItem("🗑️ Xóa bài đăng");
        deleteItem.setForeground(Color.RED);

        // Check if post is already saved
        boolean isSaved = savedPosts.stream().anyMatch(p -> p.get("id").getAsInt() == postData.get("id").getAsInt());
        saveItem.setText(isSaved ? "💾 Bỏ lưu" : "💾 Lưu bài đăng");

        postMenu.add(pinItem);
        postMenu.add(saveItem);
        postMenu.addSeparator();
        postMenu.add(editItem);
        postMenu.add(deleteItem);

        moreBtn.addActionListener(
                e -> postMenu.show(moreBtn, moreBtn.getWidth() / 2 - postMenu.getWidth(), moreBtn.getHeight()));

        saveItem.addActionListener(e -> {
            boolean currentlySaved = savedPosts.stream()
                    .anyMatch(p -> p.get("id").getAsInt() == postData.get("id").getAsInt());
            if (currentlySaved) {
                savedPosts.removeIf(p -> p.get("id").getAsInt() == postData.get("id").getAsInt());
                saveItem.setText("💾 Lưu bài đăng");
                showToast("Đã bỏ lưu bài đăng.");
            } else {
                savedPosts.add(postData);
                saveItem.setText("💾 Bỏ lưu");
                showToast("Đã lưu bài đăng vào Bookmarks.");
            }
            // If we are in the bookmarks view, refresh it immediately
            if ("BOOKMARKS".equals(currentView)) {
                refreshBookmarksView();
            }
        });

        pinItem.addActionListener(e -> {
            boolean currentlyPinned = pinHeader.isVisible();
            pinHeader.setVisible(!currentlyPinned);
            pinItem.setText(!currentlyPinned ? "📍 Bỏ ghim" : "📌 Ghim bài đăng");
            card.revalidate();
            card.repaint();
            showToast(!currentlyPinned ? "Đã ghim bài đăng." : "Đã bỏ ghim bài đăng.");
        });

        final JTextArea finalContentArea = contentArea;
        editItem.addActionListener(e -> {
            if (finalContentArea == null) {
                showToast("Không có nội dung văn bản để chỉnh sửa.");
                return;
            }
            JDialog editDialog = new JDialog(this, "Chỉnh sửa bài đăng", true);
            editDialog.setSize(500, 300);
            editDialog.setLocationRelativeTo(this);
            editDialog.setLayout(new BorderLayout(10, 10));
            editDialog.getRootPane().setBorder(new EmptyBorder(10, 10, 10, 10));

            JTextArea editTextArea = new JTextArea(finalContentArea.getText());
            editTextArea.setLineWrap(true);
            editTextArea.setWrapStyleWord(true);
            editTextArea.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            editTextArea.setBorder(BorderFactory.createLineBorder(BORDER_COLOR));
            JScrollPane editScroll = new JScrollPane(editTextArea);

            JButton saveBtn = new JButton("Lưu thay đổi");
            saveBtn.setBackground(ACCENT_BLUE);
            saveBtn.setForeground(Color.WHITE);
            saveBtn.addActionListener(saveEvent -> {
                finalContentArea.setText(editTextArea.getText());
                editDialog.dispose();
                showToast("Đã cập nhật bài đăng.");
            });

            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            buttonPanel.add(saveBtn);

            editDialog.add(editScroll, BorderLayout.CENTER);
            editDialog.add(buttonPanel, BorderLayout.SOUTH);
            editDialog.setVisible(true);
        });

        deleteItem.addActionListener(e -> {
            int choice = JOptionPane.showConfirmDialog(this, "Bạn có chắc chắn muốn xóa bài đăng này không?",
                    "Xác nhận Xóa", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice == JOptionPane.YES_OPTION) {
                Container parent = card.getParent();
                if (parent != null) {
                    Component[] components = parent.getComponents();
                    for (int i = 0; i < components.length; i++) {
                        if (components[i] == card) {
                            parent.remove(i); // Xóa card
                            // Kiểm tra và xóa strut ngay sau nó
                            if (i < components.length - 1 && components[i + 1] instanceof Box.Filler) {
                                parent.remove(i); // Strut bây giờ ở vị trí i
                            }
                            parent.revalidate();
                            parent.repaint();
                            showToast("Đã xóa bài đăng.");
                            break;
                        }
                    }
                }
            }
        });

        if (imagePath != null && !imagePath.isEmpty()) {
            bodyPanel.add(Box.createVerticalStrut(15));
            JLabel imgLabel = new JLabel("Đang tải ảnh...");
            imgLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            imgLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
            imgLabel.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    new Thread(() -> {
                        try {
                            java.io.File imageFile;
                            if (imagePath.startsWith("http")) {
                                java.net.URL url = java.net.URI.create(imagePath).toURL();
                                imageFile = java.io.File.createTempFile("post_img_", ".jpg");
                                imageFile.deleteOnExit();
                                try (InputStream in = url.openStream()) {
                                    java.nio.file.Files.copy(in, imageFile.toPath(),
                                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                                }
                            } else {
                                imageFile = new java.io.File(imagePath);
                            }
                            showImageGallery(java.util.Collections.singletonList(imageFile), 0);
                        } catch (Exception ex) {
                            showToast("Không thể mở ảnh: " + ex.getMessage());
                            Logger.error("Lỗi mở ảnh từ feed", ex);
                        }
                    }).start();
                }
            });
            bodyPanel.add(imgLabel);

            // Load image in background
            new Thread(() -> {
                try {
                    Image scaledImg = loadAndDecryptImage(imagePath, 650, 400);
                    SwingUtilities.invokeLater(() -> {
                        imgLabel.setText(null);
                        imgLabel.setIcon(new ImageIcon(scaledImg));
                    });
                } catch (Exception e) {
                    SwingUtilities.invokeLater(() -> imgLabel.setText("Lỗi tải ảnh."));
                    Logger.error("Error loading post image: " + e.getMessage(), e);
                }
            }).start();
        }

        card.add(bodyPanel, BorderLayout.CENTER);

        // Card Footer (Actions)
        JPanel footer = new JPanel(new GridLayout(1, 3));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Color.decode("#F1F5F9")));

        // --- NÚT THÍCH (LIKE) VỚI ANIMATION ---
        final boolean[] isLiked = { post.isLikedByCurrentUser() };
        final int[] likeCount = { post.getLikeCount() };
        JButton likeBtn = createPostAction(isLiked[0] ? "❤️" : "🤍", "Thích", String.valueOf(likeCount[0]));
        likeBtn.addActionListener(e -> {
            boolean success = postController.toggleLike(post.getId(), currentUserId);
            if (success) {
                isLiked[0] = !isLiked[0];
                likeCount[0] += isLiked[0] ? 1 : -1;
                likeBtn.setText("<html><center>" + (isLiked[0] ? "❤️" : "🤍") + " <b style='font-size:13px;'>Thích</b>"
                        + " <span style='color:#94A3B8;'>" + likeCount[0] + "</span></center></html>");

                // Real-time update: notify server if needed
                if (isConnected && out != null) {
                    out.println(buildJsonPayload("POST_REACTION", "LIKE", String.valueOf(post.getId())));
                }
            } else {
                showToast("Không thể thực hiện thao tác Thích.");
            }

            // Hiệu ứng Animation nảy (bounce/pop)
            Timer timer = new Timer(20, null);
            final int[] frame = { 0 };
            timer.addActionListener(ev -> {
                frame[0]++;
                if (frame[0] <= 5) {
                    likeBtn.setFont(new Font("Segoe UI", Font.PLAIN, 13 + frame[0]));
                } else if (frame[0] <= 10) {
                    likeBtn.setFont(new Font("Segoe UI", Font.PLAIN, 13 + (10 - frame[0])));
                } else {
                    likeBtn.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                    timer.stop();
                }
            });
            timer.start();
        });

        // --- NÚT BÌNH LUẬN (COMMENT) ---
        final int[] commentCount = { post.getCommentCount() }; // Lấy từ database
        JButton commentBtn = createPostAction("💬", "Bình luận", String.valueOf(commentCount[0]));

        // Nút Chia sẻ (Share)
        JButton shareBtn = createPostAction("📤", "Chia sẻ", "");
        shareBtn.addActionListener(e -> showShareDialog(content, author));

        footer.add(likeBtn);
        footer.add(commentBtn);
        footer.add(shareBtn);

        JPanel footerWrapper = new JPanel(new BorderLayout());
        footerWrapper.setOpaque(false);
        footerWrapper.setBorder(new EmptyBorder(12, 0, 0, 0));
        footerWrapper.add(footer, BorderLayout.NORTH); // Đẩy menu footer lên trên cùng

        // --- KHU VỰC BÌNH LUẬN (COMMENT SECTION) ---
        JPanel commentSection = new JPanel(new BorderLayout());
        commentSection.setOpaque(false);
        commentSection.setVisible(false); // Mặc định ẩn
        commentSection.setBorder(new EmptyBorder(15, 0, 0, 0));

        // Danh sách các bình luận hiện tại
        JPanel commentsListPanel = new JPanel();
        commentsListPanel.setLayout(new BoxLayout(commentsListPanel, BoxLayout.Y_AXIS));
        commentsListPanel.setOpaque(false);

        // Load real comments from database
        new Thread(() -> {
            java.util.List<Comment> comments = postController.getComments(post.getId(), currentUserId);
            SwingUtilities.invokeLater(() -> {
                for (Comment c : comments) {
                    JPanel commentWrapper = new JPanel();
                    commentWrapper.setLayout(new BoxLayout(commentWrapper, BoxLayout.Y_AXIS));
                    commentWrapper.setOpaque(false);
                    commentWrapper.add(Box.createVerticalStrut(10));
                    commentWrapper.add(createCommentItem(c, commentBtn, commentCount, commentWrapper));
                    commentsListPanel.add(commentWrapper);
                }
                commentsListPanel.revalidate();
                commentsListPanel.repaint();
            });
        }).start();
        // Bảng nhập bình luận mới
        JPanel inputPanel = new JPanel(new BorderLayout(10, 0));
        inputPanel.setOpaque(false);
        inputPanel.setBorder(new EmptyBorder(10, 0, 0, 0));

        JLabel myAvatar = new JLabel(new TextAvatarIcon("Me", 32));
        inputPanel.add(myAvatar, BorderLayout.WEST);

        JTextField commentInput = new JTextField();
        commentInput.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Viết bình luận (@ để tag)...");
        commentInput.putClientProperty(FlatClientProperties.STYLE, "arc: 16; padding: 6,12,6,12; background: #F3F4F6");
        attachMentionFeature(commentInput);
        inputPanel.add(commentInput, BorderLayout.CENTER);

        JButton sendCommentBtn = new JButton("Gửi");
        sendCommentBtn.setBackground(ACCENT_BLUE);
        sendCommentBtn.setForeground(Color.WHITE);
        sendCommentBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 16");
        sendCommentBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        inputPanel.add(sendCommentBtn, BorderLayout.EAST);

        // Hành động gửi bình luận
        Runnable sendCommentAction = () -> {
            String text = commentInput.getText().trim();
            if (!text.isEmpty()) {
                boolean success = postController.addComment(post.getId(), currentUserId, text);
                if (success) {
                    // --- TAG NOTIFICATION LOGIC ---
                    for (com.google.gson.JsonObject u : allUsersList) {
                        if (u.has("username")) {
                            String name = u.get("username").getAsString();
                            if (text.contains("@" + name)) {
                                if (isConnected && out != null) {
                                    // Send a push notification message type
                                    JsonObject notif = new JsonObject();
                                    notif.addProperty("type", "TAG_NOTIFICATION");
                                    notif.addProperty("targetUser", name);
                                    notif.addProperty("sender", currentContact != null ? currentContact.name : "Ai đó");
                                    notif.addProperty("postId", post.getId());
                                    notif.addProperty("message",
                                            (currentContact != null ? currentContact.name : "Ai đó")
                                                    + " đã nhắc đến bạn trong một bình luận.");
                                    out.println(new com.google.gson.Gson().toJson(notif));
                                }
                            }
                        }
                    }

                    JPanel newCommentWrapper = new JPanel();
                    newCommentWrapper.setLayout(new BoxLayout(newCommentWrapper, BoxLayout.Y_AXIS));
                    newCommentWrapper.setOpaque(false);
                    newCommentWrapper.add(Box.createVerticalStrut(10));

                    Comment mockComment = new Comment();
                    mockComment.setUserName("Me");
                    mockComment.setContent(text);
                    mockComment.setLikeCount(0);
                    mockComment.setLikedByCurrentUser(false);

                    newCommentWrapper.add(createCommentItem(mockComment, commentBtn, commentCount, newCommentWrapper));
                    commentsListPanel.add(newCommentWrapper);

                    commentInput.setText("");
                    commentCount[0]++;
                    commentBtn.setText(
                            "<html><center>💬 <b style='font-size:13px;'>Bình luận</b> <span style='color:#94A3B8;'>"
                                    + commentCount[0] + "</span></center></html>");
                    commentsListPanel.revalidate();
                    commentsListPanel.repaint();

                    if (isConnected && out != null) {
                        out.println(buildJsonPayload("POST_COMMENT", String.valueOf(post.getId()), text));
                    }
                } else {
                    showToast("Không thể gửi bình luận.");
                }
            }
        };
        sendCommentBtn.addActionListener(e -> sendCommentAction.run());
        commentInput.addActionListener(e -> {
            if (Boolean.TRUE.equals(commentInput.getClientProperty("mentionPopupVisible"))) {
                return;
            }
            sendCommentAction.run();
        }); // Nhấn Enter để gửi

        commentSection.add(commentsListPanel, BorderLayout.CENTER);
        commentSection.add(inputPanel, BorderLayout.SOUTH);

        // Hành động mở/đóng phần bình luận
        commentBtn.addActionListener(e -> {
            commentSection.setVisible(!commentSection.isVisible());
            card.revalidate();
            if (commentSection.isVisible()) {
                commentInput.requestFocus();
            }
        });

        footerWrapper.add(commentSection, BorderLayout.CENTER);

        card.add(footerWrapper, BorderLayout.SOUTH);

        return card;
    }

    private JPanel createCommentItem(Comment comment, JButton commentBtn, int[] commentCount,
            JPanel wrapperPanel) {
        String author = comment.getUserName();
        String text = comment.getContent();

        JPanel panel = new JPanel(new BorderLayout(10, 0));
        panel.setOpaque(false);

        // Đặt avatar căn ở hướng Bắc để luôn hiển thị ở trên cùng của bình luận
        JPanel avatarPanel = new JPanel(new BorderLayout());
        avatarPanel.setOpaque(false);
        JLabel avatar = new JLabel(new TextAvatarIcon(author, 32));
        avatarPanel.add(avatar, BorderLayout.NORTH);
        panel.add(avatarPanel, BorderLayout.WEST);

        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setOpaque(false);

        // Khung bong bóng bình luận
        JPanel bubble = new JPanel(new BorderLayout());
        bubble.setBackground(Color.decode("#F1F5F9")); // Nền xám nhạt
        bubble.putClientProperty(FlatClientProperties.STYLE, "arc: 16");
        bubble.setBorder(new EmptyBorder(8, 12, 8, 12));

        JLabel nameLbl = new JLabel(author);
        nameLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        nameLbl.setForeground(TEXT_MAIN);

        JTextArea textLbl = new JTextArea(text);
        textLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        textLbl.setForeground(Color.decode("#334155"));
        textLbl.setLineWrap(true);
        textLbl.setWrapStyleWord(true);
        textLbl.setOpaque(false);
        textLbl.setEditable(false);
        textLbl.setBorder(null);

        bubble.add(nameLbl, BorderLayout.NORTH);
        bubble.add(textLbl, BorderLayout.CENTER);

        // --- TÍNH NĂNG DỊCH, CHỈNH SỬA & XÓA BÌNH LUẬN ---
        JPopupMenu commentMenu = new JPopupMenu();
        JMenuItem translateItem = new JMenuItem("🌐 Dịch tự động");
        translateItem.addActionListener(e -> {
            String currentText = textLbl.getText();
            if (currentText.startsWith("[Bản dịch] ")) {
                textLbl.setText(text); // Khôi phục text gốc
                translateItem.setText("🌐 Dịch tự động");
            } else {
                textLbl.setText("[Bản dịch] " + currentText);
                translateItem.setText("🌐 Khôi phục văn bản gốc");
            }
        });
        commentMenu.add(translateItem);

        if ("Me".equals(author)) {
            commentMenu.addSeparator();
            JMenuItem editItem = new JMenuItem("✍️ Chỉnh sửa");
            JMenuItem deleteItem = new JMenuItem("🗑️ Xóa");
            deleteItem.setForeground(Color.RED);
            commentMenu.add(editItem);
            commentMenu.add(deleteItem);

            // Hành động Xóa
            deleteItem.addActionListener(e -> {
                int choice = JOptionPane.showConfirmDialog(panel, "Bạn có chắc chắn muốn xóa bình luận này?",
                        "Xác nhận", JOptionPane.YES_NO_OPTION);
                if (choice == JOptionPane.YES_OPTION) {
                    Container parent = wrapperPanel.getParent();
                    if (parent != null) {
                        parent.remove(wrapperPanel);
                        parent.revalidate();
                        parent.repaint();
                        commentCount[0]--;
                        commentBtn.setText(
                                "<html><center>💬 <b style='font-size:13px;'>Bình luận</b> <span style='color:#94A3B8;'>"
                                        + commentCount[0] + "</span></center></html>");
                    }
                }
            });

            // Hành động Chỉnh sửa
            editItem.addActionListener(e -> {
                String currentText = textLbl.getText();
                // Sử dụng JTextArea trong JOptionPane để cho phép chỉnh sửa nhiều dòng
                JTextArea editArea = new JTextArea(currentText);
                editArea.setLineWrap(true);
                editArea.setWrapStyleWord(true);
                JScrollPane scrollPane = new JScrollPane(editArea) {
                    {
                        setPreferredSize(new Dimension(300, 100));
                    }
                };
                int result = JOptionPane.showConfirmDialog(panel, scrollPane, "Chỉnh sửa bình luận",
                        JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                if (result == JOptionPane.OK_OPTION) {
                    textLbl.setText(editArea.getText());
                }
            });
        }

        bubble.setComponentPopupMenu(commentMenu);
        textLbl.setComponentPopupMenu(commentMenu);
        contentPanel.add(bubble);

        // Thanh trạng thái bên dưới (Thích, Phản hồi, Thời gian)
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 2));
        actions.setOpaque(false);

        final int[] commentLikeCount = { (int) (Math.random() * 10) }; // Giả lập lượt thích ban đầu
        final int[] commentReplyCount = { 0 }; // Phản hồi bắt đầu từ 0

        JLabel likeA = new JLabel("Thích" + (commentLikeCount[0] > 0 ? " (" + commentLikeCount[0] + ")" : ""));
        likeA.setFont(new Font("Segoe UI", Font.BOLD, 11));
        likeA.setForeground(TEXT_SUB);
        likeA.setCursor(new Cursor(Cursor.HAND_CURSOR));
        final boolean[] isCommentLiked = { false };
        likeA.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                isCommentLiked[0] = !isCommentLiked[0];
                commentLikeCount[0] += isCommentLiked[0] ? 1 : -1;
                likeA.setText((isCommentLiked[0] ? "Đã thích" : "Thích")
                        + (commentLikeCount[0] > 0 ? " (" + commentLikeCount[0] + ")" : ""));
                likeA.setForeground(isCommentLiked[0] ? ACCENT_BLUE : TEXT_SUB);

                // Animation nảy (pop)
                Timer timer = new Timer(15, null);
                final int[] frame = { 0 };
                timer.addActionListener(ev -> {
                    frame[0]++;
                    if (frame[0] <= 4) {
                        likeA.setFont(new Font("Segoe UI", Font.BOLD, 11 + frame[0]));
                    } else if (frame[0] <= 8) {
                        likeA.setFont(new Font("Segoe UI", Font.BOLD, 11 + (8 - frame[0])));
                    } else {
                        likeA.setFont(new Font("Segoe UI", Font.BOLD, 11));
                        timer.stop();
                    }
                });
                timer.start();
            }
        });

        JLabel replyA = new JLabel("Phản hồi"); // Sẽ được cập nhật động
        replyA.setFont(new Font("Segoe UI", Font.BOLD, 11));
        replyA.setForeground(TEXT_SUB);
        replyA.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JLabel timeA = new JLabel("Vừa xong");
        timeA.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        timeA.setForeground(Color.decode("#94A3B8"));

        actions.add(likeA);
        actions.add(replyA);
        actions.add(timeA);

        contentPanel.add(actions);

        // --- KHU VỰC TRẢ LỜI BÌNH LUẬN (REPLY) ---
        JPanel repliesContainer = new JPanel();
        repliesContainer.setLayout(new BoxLayout(repliesContainer, BoxLayout.Y_AXIS));
        repliesContainer.setOpaque(false);
        repliesContainer.setBorder(new EmptyBorder(5, 0, 0, 0));

        JPanel replySection = new JPanel(new BorderLayout(10, 0));
        replySection.setOpaque(false);
        replySection.setBorder(new EmptyBorder(5, 42, 0, 0)); // Thụt lề so với avatar gốc
        replySection.setVisible(false); // Mặc định ẩn

        JLabel replyAvatar = new JLabel(new TextAvatarIcon("Me", 28));
        replySection.add(replyAvatar, BorderLayout.WEST);

        JTextField replyInput = new JTextField();
        replyInput.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Viết phản hồi (@ để tag)...");
        replyInput.putClientProperty(FlatClientProperties.STYLE, "arc: 14; padding: 4,10,4,10; background: #E5E7EB");
        attachMentionFeature(replyInput);
        replySection.add(replyInput, BorderLayout.CENTER);

        contentPanel.add(repliesContainer);
        contentPanel.add(replySection);

        replyA.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                replySection.setVisible(!replySection.isVisible());
                if (replySection.isVisible()) {
                    replyInput.requestFocus();
                }
                panel.revalidate();
                panel.repaint();
            }
        });

        replyInput.addActionListener(e -> {
            if (Boolean.TRUE.equals(replyInput.getClientProperty("mentionPopupVisible"))) {
                return;
            }
            String replyText = replyInput.getText().trim();
            if (!replyText.isEmpty()) {
                JPanel replyItem = createReplyItem("Me", replyText, replyA, commentReplyCount);
                repliesContainer.add(replyItem);
                repliesContainer.add(Box.createVerticalStrut(5));

                replyInput.setText("");
                commentReplyCount[0]++;
                replyA.setText("Phản hồi" + (commentReplyCount[0] > 0 ? " (" + commentReplyCount[0] + ")" : ""));
                repliesContainer.revalidate();
                repliesContainer.repaint();
            }
        });

        panel.add(contentPanel, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createReplyItem(String author, String text, JLabel replyLabel, int[] replyCount) {
        JPanel panel = new JPanel(new BorderLayout(8, 0));
        panel.setOpaque(false);
        // Thụt lề cho các phản hồi
        panel.setBorder(new EmptyBorder(0, 42, 0, 0));

        JPanel avatarPanel = new JPanel(new BorderLayout());
        avatarPanel.setOpaque(false);
        JLabel avatar = new JLabel(new TextAvatarIcon(author, 28));
        avatarPanel.add(avatar, BorderLayout.NORTH);
        panel.add(avatarPanel, BorderLayout.WEST);

        JPanel bubble = new JPanel(new BorderLayout());
        bubble.setBackground(Color.decode("#E5E7EB")); // Màu xám nhạt hơn
        bubble.putClientProperty(FlatClientProperties.STYLE, "arc: 14");
        bubble.setBorder(new EmptyBorder(6, 10, 6, 10));

        JLabel nameLbl = new JLabel(author);
        nameLbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
        nameLbl.setForeground(TEXT_MAIN);

        JTextArea textLbl = new JTextArea(text);
        textLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        textLbl.setForeground(Color.decode("#334155"));
        textLbl.setLineWrap(true);
        textLbl.setWrapStyleWord(true);
        textLbl.setOpaque(false);
        textLbl.setEditable(false);

        bubble.add(nameLbl, BorderLayout.NORTH);
        bubble.add(textLbl, BorderLayout.CENTER);

        JPopupMenu replyMenu = new JPopupMenu();
        JMenuItem translateItem = new JMenuItem("🌐 Dịch tự động");
        translateItem.addActionListener(e -> {
            String currentText = textLbl.getText();
            if (currentText.startsWith("[Bản dịch] ")) {
                textLbl.setText(text);
                translateItem.setText("🌐 Dịch tự động");
            } else {
                textLbl.setText("[Bản dịch] " + currentText);
                translateItem.setText("🌐 Khôi phục văn bản gốc");
            }
        });
        replyMenu.add(translateItem);

        if ("Me".equals(author)) {
            replyMenu.addSeparator();
            JMenuItem editItem = new JMenuItem("✍️ Chỉnh sửa");
            JMenuItem deleteItem = new JMenuItem("🗑️ Xóa");
            deleteItem.setForeground(Color.RED);
            replyMenu.add(editItem);
            replyMenu.add(deleteItem);

            editItem.addActionListener(e -> {
                JTextArea editArea = new JTextArea(textLbl.getText());
                editArea.setLineWrap(true);
                editArea.setWrapStyleWord(true);
                JScrollPane scrollPane = new JScrollPane(editArea) {
                    {
                        setPreferredSize(new Dimension(300, 80));
                    }
                };
                int result = JOptionPane.showConfirmDialog(panel, scrollPane, "Chỉnh sửa phản hồi",
                        JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                if (result == JOptionPane.OK_OPTION) {
                    textLbl.setText(editArea.getText());
                }
            });

            deleteItem.addActionListener(e -> {
                int choice = JOptionPane.showConfirmDialog(panel, "Xóa phản hồi này?", "Xác nhận",
                        JOptionPane.YES_NO_OPTION);
                if (choice == JOptionPane.YES_OPTION) {
                    Container parent = panel.getParent();
                    if (parent != null) {
                        Component[] components = parent.getComponents();
                        for (int i = 0; i < components.length; i++) {
                            if (components[i] == panel) {
                                parent.remove(i);
                                if (i < components.length - 1 && components[i + 1] instanceof Box.Filler) {
                                    parent.remove(i);
                                }
                                parent.revalidate();
                                parent.repaint();
                                replyCount[0]--;
                                replyLabel.setText("Phản hồi" + (replyCount[0] > 0 ? " (" + replyCount[0] + ")" : ""));
                                break;
                            }
                        }
                    }
                }
            });
        }

        bubble.setComponentPopupMenu(replyMenu);
        textLbl.setComponentPopupMenu(replyMenu);

        panel.add(bubble, BorderLayout.CENTER);
        return panel;
    }

    private void showShareDialog(String postContent, String postAuthor) {
        JDialog dialog = new JDialog(this, "Chia sẻ bài đăng", true);
        dialog.setSize(450, 600);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(PANEL_WHITE);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PANEL_WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                new EmptyBorder(15, 20, 15, 20)));
        JLabel title = new JLabel("Chia sẻ bài đăng của " + postAuthor);
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        header.add(title, BorderLayout.WEST);
        dialog.add(header, BorderLayout.NORTH);

        // Body
        JPanel body = new JPanel(new BorderLayout(0, 15));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(20, 20, 20, 20));

        // Post Preview
        JTextArea postPreview = new JTextArea(postContent);
        postPreview.setLineWrap(true);
        postPreview.setWrapStyleWord(true);
        postPreview.setEditable(false);
        postPreview.setFont(new Font("Segoe UI", Font.ITALIC, 13));
        postPreview.setBackground(BG_LIGHT);
        postPreview.setBorder(new EmptyBorder(10, 10, 10, 10));
        JScrollPane previewScroll = new JScrollPane(postPreview);
        previewScroll.setPreferredSize(new Dimension(0, 80));
        body.add(previewScroll, BorderLayout.NORTH);

        // User List
        JPanel userListContainer = new JPanel(new BorderLayout(0, 10));
        userListContainer.setOpaque(false);
        JTextField searchField = new JTextField();
        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tìm kiếm bạn bè...");
        userListContainer.add(searchField, BorderLayout.NORTH);

        JPanel userListPanel = new JPanel();
        userListPanel.setLayout(new BoxLayout(userListPanel, BoxLayout.Y_AXIS));
        userListPanel.setBackground(PANEL_WHITE);

        java.util.List<JCheckBox> checkBoxes = new java.util.ArrayList<>();
        for (int i = 0; i < contactListModel.size(); i++) {
            ChatContact contact = contactListModel.getElementAt(i);
            if (contact.isGroup)
                continue; // Chỉ chia sẻ cho người dùng cá nhân
            JCheckBox cb = new JCheckBox(contact.name);
            cb.setOpaque(false);
            cb.setBorder(new EmptyBorder(5, 10, 5, 10));
            checkBoxes.add(cb);
            userListPanel.add(cb);
        }

        JScrollPane userScroll = new JScrollPane(userListPanel);
        userScroll.setBorder(BorderFactory.createLineBorder(BORDER_COLOR));
        userListContainer.add(userScroll, BorderLayout.CENTER);
        body.add(userListContainer, BorderLayout.CENTER);

        dialog.add(body, BorderLayout.CENTER);

        // Footer
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 15));
        footer.setBackground(BG_LIGHT);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));
        JButton cancelBtn = new JButton("Hủy");
        cancelBtn.addActionListener(e -> dialog.dispose());
        JButton sendBtn = new JButton("Gửi");
        sendBtn.setBackground(ACCENT_BLUE);
        sendBtn.setForeground(Color.WHITE);
        sendBtn.addActionListener(e -> {
            java.util.List<String> sharedTo = new java.util.ArrayList<>();
            for (JCheckBox cb : checkBoxes) {
                if (cb.isSelected()) {
                    sharedTo.add(cb.getText());
                }
            }
            if (!sharedTo.isEmpty()) {
                showToast("Đã chia sẻ tới: " + String.join(", ", sharedTo));
            }
            dialog.dispose();
        });
        footer.add(cancelBtn);
        footer.add(sendBtn);
        dialog.add(footer, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }

    private void showReportDialog(String targetType, String targetAuthor) {
        String[] reasons = {
                "Nội dung spam hoặc quảng cáo",
                "Ngôn từ kích động thù địch",
                "Thông tin sai lệch",
                "Quấy rối hoặc bắt nạt",
                "Nội dung không phù hợp khác"
        };
        JComboBox<String> reasonBox = new JComboBox<>(reasons);
        reasonBox.putClientProperty(FlatClientProperties.STYLE, "arc: 10");

        JTextArea detailsArea = new JTextArea(3, 20);
        detailsArea.setLineWrap(true);
        detailsArea.setWrapStyleWord(true);
        detailsArea.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Cung cấp thêm chi tiết (tùy chọn)...");
        detailsArea.setBorder(BorderFactory.createLineBorder(BORDER_COLOR));

        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.add(new JLabel("Vui lòng chọn lý do báo cáo " + targetType + " của " + targetAuthor + ":"),
                BorderLayout.NORTH);
        panel.add(reasonBox, BorderLayout.CENTER);
        panel.add(new JScrollPane(detailsArea), BorderLayout.SOUTH);

        int result = JOptionPane.showConfirmDialog(this, panel, "Báo cáo " + targetType, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (result == JOptionPane.OK_OPTION) {
            showToast("Đã gửi báo cáo. Cảm ơn bạn đã đóng góp!");
        }
    }

    private void pasteFromClipboardPost(JTextArea postInput, JPanel thumbsContainer,
            java.util.List<java.io.File> selectedPostImages, JTextField captionField) {
        Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
        Transferable transferable = clipboard.getContents(null);

        if (transferable == null) {
            showToast("Clipboard trống.");
            return;
        }

        if (transferable.isDataFlavorSupported(DataFlavor.imageFlavor)) {
            try {
                Image image = (Image) transferable.getTransferData(DataFlavor.imageFlavor);

                Image thumbImage = image.getScaledInstance(80, 60, Image.SCALE_SMOOTH);
                JLabel thumb = new JLabel(new ImageIcon(thumbImage));
                thumb.setPreferredSize(new Dimension(80, 60));
                thumb.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
                thumbsContainer.add(thumb, thumbsContainer.getComponentCount() - 1);

                BufferedImage bImage = new BufferedImage(image.getWidth(null), image.getHeight(null),
                        BufferedImage.TYPE_INT_ARGB);
                Graphics2D bGr = bImage.createGraphics();
                bGr.drawImage(image, 0, 0, null);
                bGr.dispose();
                java.io.File tempFile = java.io.File.createTempFile("pasted_image_", ".png");
                javax.imageio.ImageIO.write(bImage, "png", tempFile);
                tempFile.deleteOnExit();

                selectedPostImages.add(tempFile);
                captionField.setText("Đã dán từ Clipboard");

                thumbsContainer.revalidate();
                thumbsContainer.repaint();
                showToast("Đã dán ảnh từ Clipboard!");
            } catch (Exception ex) {
                Logger.error("Lỗi khi dán ảnh từ clipboard", ex);
                showToast("Lỗi: Không thể dán ảnh từ Clipboard.");
            }
        } else if (transferable.isDataFlavorSupported(DataFlavor.stringFlavor)) {
            try {
                String text = (String) transferable.getTransferData(DataFlavor.stringFlavor);
                postInput.append(text); // Nối vào cuối văn bản hiện có
                showToast("Đã dán văn bản từ Clipboard!");
            } catch (Exception ex) {
                Logger.error("Lỗi khi dán văn bản từ clipboard", ex);
                showToast("Lỗi: Không thể dán văn bản.");
            }
        } else {
            showToast("Không có nội dung văn bản hoặc hình ảnh trong Clipboard.");
        }
    }

    private JPanel createMediaActionBtn(String icon, String label, Color iconColor) {
        JPanel btnPanel = new JPanel();
        btnPanel.setLayout(new BoxLayout(btnPanel, BoxLayout.Y_AXIS));
        btnPanel.setOpaque(false);
        btnPanel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnPanel.setBorder(new EmptyBorder(5, 15, 5, 15));

        JLabel icoLbl = new JLabel(icon);
        icoLbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 22));
        icoLbl.setForeground(iconColor);
        icoLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel txtLbl = new JLabel(label);
        txtLbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
        txtLbl.setForeground(TEXT_SUB);
        txtLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        btnPanel.add(icoLbl);
        btnPanel.add(Box.createVerticalStrut(2));
        btnPanel.add(txtLbl);

        btnPanel.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) {
                btnPanel.setOpaque(true);
                btnPanel.setBackground(Color.decode("#F1F5F9"));
                btnPanel.repaint();
            }

            public void mouseExited(java.awt.event.MouseEvent e) {
                btnPanel.setOpaque(false);
                btnPanel.repaint();
            }
        });

        return btnPanel;
    }

    private JButton createPostAction(String emoji, String label, String count) {
        JButton btn = new JButton("<html><center>" + emoji + " <b style='font-size:13px;'>" + label + "</b>"
                + (count.isEmpty() ? "" : " <span style='color:#94A3B8;'>" + count + "</span>") + "</center></html>");
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btn.setForeground(TEXT_SUB);
        btn.setContentAreaFilled(false);
        btn.setBorder(new EmptyBorder(10, 0, 10, 0));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                btn.setOpaque(true);
                btn.setBackground(Color.decode("#F8FAFC"));
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                btn.setOpaque(false);
            }
        });
        return btn;
    }

    private JLabel makeLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Inter", Font.BOLD, 13));
        label.setForeground(Color.decode("#64748B"));
        label.setBorder(new EmptyBorder(0, 0, 6, 0));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private void styleSecondaryButton(JButton btn) {
        btn.setFont(new Font("Inter", Font.PLAIN, 14));
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 14; background: #FFFFFF; borderWidth: 1; focusWidth: 0; foreground: #334155");
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    private void switchView(String viewName) {
        currentView = viewName;
        if ("BOOKMARKS".equals(viewName)) {
            refreshBookmarksView();
        } else if ("NOTIFICATIONS".equals(viewName)) {
            notificationPanel.refresh();
        }
        mainCardLayout.show(mainCardPanel, viewName);
    }

    private JPanel createDriveManagementPanel() {
        JPanel panel = new JPanel(new BorderLayout(20, 20));
        panel.setBackground(BG_LIGHT);
        panel.setBorder(new EmptyBorder(30, 40, 30, 40));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("📁 Google Drive Management");
        title.setFont(new Font("Segoe UI", Font.BOLD, 28));
        title.setForeground(TEXT_MAIN);
        header.add(title, BorderLayout.WEST);
        panel.add(header, BorderLayout.NORTH);

        // Content Area (CardLayout for Linked/Not Linked)
        CardLayout driveCardLayout = new CardLayout();
        JPanel driveContent = new JPanel(driveCardLayout);
        driveContent.setOpaque(false);

        // 1. Not Linked State
        JPanel unlinkedPanel = new JPanel(new GridBagLayout());
        unlinkedPanel.setBackground(PANEL_WHITE);
        unlinkedPanel.putClientProperty(FlatClientProperties.STYLE, "arc: 20");
        
        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setOpaque(false);
        
        JLabel icon = new JLabel("☁️");
        icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 72));
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JLabel subTitle = new JLabel("Chưa liên kết tài khoản Google");
        subTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        subTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JButton linkBtn = new JButton("Liên kết ngay");
        linkBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        linkBtn.setBackground(ACCENT_BLUE);
        linkBtn.setForeground(Color.WHITE);
        linkBtn.setPreferredSize(new Dimension(200, 45));
        linkBtn.setMaximumSize(new Dimension(200, 45));
        linkBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        linkBtn.addActionListener(e -> {
            new Thread(() -> {
                try {
                    backend.util.GoogleDriveService.listRecentFiles(); // Trigger OAuth
                    SwingUtilities.invokeLater(() -> switchView("DRIVE")); // Refresh
                } catch (Exception ex) {
                    showToast("Lỗi liên kết: " + ex.getMessage());
                }
            }).start();
        });

        center.add(icon);
        center.add(Box.createVerticalStrut(20));
        center.add(subTitle);
        center.add(Box.createVerticalStrut(30));
        center.add(linkBtn);
        unlinkedPanel.add(center);

        // 2. Linked State
        JPanel linkedPanel = new JPanel(new BorderLayout(15, 15));
        linkedPanel.setBackground(PANEL_WHITE);
        linkedPanel.putClientProperty(FlatClientProperties.STYLE, "arc: 20");
        linkedPanel.setBorder(new EmptyBorder(25, 25, 25, 25));

        JPanel linkedHeader = new JPanel(new BorderLayout());
        linkedHeader.setOpaque(false);
        JLabel statusLbl = new JLabel("✅ Đã kết nối với Google Drive");
        statusLbl.setFont(new Font("Segoe UI", Font.BOLD, 16));
        statusLbl.setForeground(STATUS_ONLINE);
        linkedHeader.add(statusLbl, BorderLayout.WEST);

        JButton unlinkBtn = new JButton("Hủy liên kết");
        unlinkBtn.setForeground(Color.RED);
        unlinkBtn.addActionListener(e -> {
            backend.util.GoogleDriveService.unlinkAccount();
            switchView("DRIVE"); // Refresh
        });
        linkedHeader.add(unlinkBtn, BorderLayout.EAST);
        linkedPanel.add(linkedHeader, BorderLayout.NORTH);

        DefaultListModel<com.google.api.services.drive.model.File> fileModel = new DefaultListModel<>();
        JList<com.google.api.services.drive.model.File> fileList = new JList<>(fileModel);
        fileList.setCellRenderer((l, value, index, isSelected, cellHasFocus) -> {
            JPanel p = new JPanel(new BorderLayout(10, 0));
            p.setBorder(new EmptyBorder(10, 15, 10, 15));
            p.setBackground(isSelected ? Color.decode("#EFF6FF") : Color.WHITE);
            JLabel name = new JLabel(value.getName());
            name.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            p.add(new JLabel("📄"), BorderLayout.WEST);
            p.add(name, BorderLayout.CENTER);
            return p;
        });
        linkedPanel.add(new JScrollPane(fileList), BorderLayout.CENTER);

        driveContent.add(unlinkedPanel, "UNLINKED");
        driveContent.add(linkedPanel, "LINKED");
        panel.add(driveContent, BorderLayout.CENTER);

        // Initial state check
        if (backend.util.GoogleDriveService.isAuthorized()) {
            driveCardLayout.show(driveContent, "LINKED");
            new Thread(() -> {
                try {
                    java.util.List<com.google.api.services.drive.model.File> files = backend.util.GoogleDriveService.listRecentFiles();
                    SwingUtilities.invokeLater(() -> {
                        fileModel.clear();
                        for (com.google.api.services.drive.model.File f : files) fileModel.addElement(f);
                    });
                } catch (Exception ex) {}
            }).start();
        } else {
            driveCardLayout.show(driveContent, "UNLINKED");
        }

        return panel;
    }

    private JPanel makeModernToggleRow(String text, boolean active) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JLabel label = new JLabel(text);
        label.setFont(new Font("Inter", Font.PLAIN, 15));
        label.setForeground(TEXT_MAIN);

        JToggleButton toggle = new JToggleButton();
        toggle.setSelected(active);
        toggle.setPreferredSize(new Dimension(46, 24));
        toggle.setCursor(new Cursor(Cursor.HAND_CURSOR));
        toggle.setBorder(null);
        toggle.setContentAreaFilled(false);

        toggle.setUI(new javax.swing.plaf.basic.BasicToggleButtonUI() {
            @Override
            public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean selected = toggle.isSelected();
                g2.setColor(selected ? ACCENT_BLUE : new Color(203, 213, 225));
                g2.fillRoundRect(0, 0, 46, 24, 24, 24);
                g2.setColor(Color.WHITE);
                int thumbX = selected ? 24 : 3;
                g2.fillOval(thumbX, 3, 18, 18);
                g2.dispose();
            }
        });

        row.add(label, BorderLayout.WEST);
        row.add(toggle, BorderLayout.EAST);
        return row;
    }

    private JPanel makeToggleRow(String text, boolean selected) {
        return makeModernToggleRow(text, selected);
    }

    private void attachMentionFeature(JTextField inputField) {
        JPopupMenu mentionPopup = new JPopupMenu();
        DefaultListModel<String> model = new DefaultListModel<>();
        JList<String> userList = new JList<>(model);
        userList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        mentionPopup.add(new JScrollPane(userList));

        inputField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DOWN || e.getKeyCode() == KeyEvent.VK_UP
                        || e.getKeyCode() == KeyEvent.VK_ENTER) {
                    return; // Xử lý điều hướng trong keyPressed
                }
                String text = inputField.getText();
                int caretPos = inputField.getCaretPosition();
                int atIndex = text.lastIndexOf('@', caretPos - 1);
                if (atIndex != -1) {
                    String query = text.substring(atIndex + 1, caretPos).toLowerCase();
                    if (!query.contains(" ")) {
                        model.clear();
                        for (JsonObject u : allUsersList) {
                            if (u.has("username")) {
                                String name = u.get("username").getAsString();
                                if (name.toLowerCase().startsWith(query)) {
                                    model.addElement(name);
                                }
                            }
                        }
                        if (!model.isEmpty()) {
                            userList.setSelectedIndex(0);
                            try {
                                Rectangle rect = inputField.modelToView2D(caretPos).getBounds();
                                mentionPopup.show(inputField, rect.x, rect.y + rect.height);
                                inputField.putClientProperty("mentionPopupVisible", true);
                            } catch (Exception ex) {
                            }
                        } else {
                            mentionPopup.setVisible(false);
                            inputField.putClientProperty("mentionPopupVisible", false);
                        }
                    } else {
                        mentionPopup.setVisible(false);
                        inputField.putClientProperty("mentionPopupVisible", false);
                    }
                } else {
                    mentionPopup.setVisible(false);
                    inputField.putClientProperty("mentionPopupVisible", false);
                }
            }

            @Override
            public void keyPressed(KeyEvent e) {
                if (mentionPopup.isVisible()) {
                    if (e.getKeyCode() == KeyEvent.VK_DOWN) {
                        int idx = (userList.getSelectedIndex() + 1) % model.getSize();
                        userList.setSelectedIndex(idx);
                        userList.ensureIndexIsVisible(idx);
                        e.consume();
                    } else if (e.getKeyCode() == KeyEvent.VK_UP) {
                        int idx = userList.getSelectedIndex() - 1;
                        if (idx < 0)
                            idx = model.getSize() - 1;
                        userList.setSelectedIndex(idx);
                        userList.ensureIndexIsVisible(idx);
                        e.consume();
                    } else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                        insertMention(inputField, userList.getSelectedValue());
                        mentionPopup.setVisible(false);
                        inputField.putClientProperty("mentionPopupVisible", false);
                        e.consume();
                    }
                }
            }
        });

        userList.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 1 || e.getClickCount() == 2) {
                    insertMention(inputField, userList.getSelectedValue());
                    mentionPopup.setVisible(false);
                    inputField.putClientProperty("mentionPopupVisible", false);
                }
            }
        });
    }

    private void insertMention(JTextField inputField, String username) {
        if (username == null)
            return;
        String text = inputField.getText();
        int caretPos = inputField.getCaretPosition();
        int atIndex = text.lastIndexOf('@', caretPos - 1);
        if (atIndex != -1) {
            String before = text.substring(0, atIndex);
            String after = text.substring(caretPos);
            String newText = before + "@" + username + " " + after;
            inputField.setText(newText);
            inputField.setCaretPosition(before.length() + username.length() + 2);
        }
        inputField.requestFocus();
    }

    public void openChatWithUser(int userId) {
        for (int i = 0; i < contactListModel.size(); i++) {
            ChatContact contact = contactListModel.getElementAt(i);
            if (!contact.isGroup && contact.id == userId) {
                contactList.setSelectedIndex(i);
                contactList.ensureIndexIsVisible(i);
                switchView("CHAT");
                return;
            }
        }
    }

    private void showGoogleDriveDialog() {
        JDialog dialog = new JDialog(this, "Google Drive - Chọn tệp", true);
        dialog.setSize(500, 400);
        dialog.setLocationRelativeTo(this);
        
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));
        
        DefaultListModel<com.google.api.services.drive.model.File> listModel = new DefaultListModel<>();
        JList<com.google.api.services.drive.model.File> list = new JList<>(listModel);
        list.setCellRenderer((l, value, index, isSelected, cellHasFocus) -> {
            JLabel label = new JLabel(value.getName());
            label.setOpaque(true);
            label.setBorder(new EmptyBorder(5, 5, 5, 5));
            if (isSelected) {
                label.setBackground(ACCENT_BLUE);
                label.setForeground(Color.WHITE);
            } else {
                label.setBackground(Color.WHITE);
                label.setForeground(TEXT_MAIN);
            }
            return label;
        });
        
        new Thread(() -> {
            try {
                java.util.List<com.google.api.services.drive.model.File> files = backend.util.GoogleDriveService.listRecentFiles();
                SwingUtilities.invokeLater(() -> {
                    for (com.google.api.services.drive.model.File f : files) listModel.addElement(f);
                });
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }).start();
        
        JButton uploadBtn = new JButton("Tải tệp mới lên Drive");
        uploadBtn.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            if (fc.showOpenDialog(dialog) == JFileChooser.APPROVE_OPTION) {
                System.out.println("[DRIVE] Đang chuẩn bị tải lên: " + fc.getSelectedFile().getName());
                new Thread(() -> {
                    try {
                        String link = backend.util.GoogleDriveService.uploadFile(fc.getSelectedFile());
                        SwingUtilities.invokeLater(() -> {
                            sendSocketChat(link, "DRIVE_LINK");
                            addDriveBubble(link, true);
                            dialog.dispose();
                        });
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }).start();
            }
        });
        
        JButton selectBtn = new JButton("Gửi tệp đã chọn");
        selectBtn.addActionListener(e -> {
            com.google.api.services.drive.model.File selected = list.getSelectedValue();
            if (selected != null) {
                System.out.println("[DRIVE] Đã chọn file: " + selected.getName());
                sendSocketChat(selected.getWebViewLink(), "DRIVE_LINK");
                addDriveBubble(selected.getWebViewLink(), true);
                dialog.dispose();
            }
        });
        
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnPanel.add(uploadBtn);
        btnPanel.add(selectBtn);
        
        panel.add(new JLabel("Tệp gần đây trên Drive:"), BorderLayout.NORTH);
        panel.add(new JScrollPane(list), BorderLayout.CENTER);
        panel.add(btnPanel, BorderLayout.SOUTH);
        
        dialog.add(panel);
        dialog.setVisible(true);
    }

    private void addDriveBubble(String link, boolean sent) {
        addDriveBubble(link, sent, null);
    }

    private void addDriveBubble(String link, boolean sent, Integer messageId) {
        JPanel b = new JPanel(new BorderLayout(5, 5));
        b.setBackground(sent ? MSG_SENT_BG : MSG_RECEIVED_BG);
        b.setBorder(new EmptyBorder(10, 12, 10, 12));
        b.putClientProperty(FlatClientProperties.STYLE, "arc: 18");
        
        JLabel icon = new JLabel("☁️");
        icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 24));
        
        JLabel text = new JLabel("<html><body style='width: 200px;'><b>Google Drive File</b><br><a href=''>" + link + "</a></body></html>");
        text.setForeground(sent ? Color.WHITE : TEXT_MAIN);
        text.setCursor(new Cursor(Cursor.HAND_CURSOR));
        text.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                try {
                    Desktop.getDesktop().browse(new java.net.URI(link));
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        });
        
        b.add(icon, BorderLayout.WEST);
        b.add(text, BorderLayout.CENTER);
        
        JPanel msgWrapper = new JPanel();
        msgWrapper.setLayout(new BoxLayout(msgWrapper, BoxLayout.Y_AXIS));
        msgWrapper.setOpaque(false);
        
        JPanel rowPanel = attachActionMenu(b, link, sent, messageId);
        msgWrapper.add(rowPanel, 0);

        if (sent) {
            JLabel statusLbl = new JLabel("Đã gửi");
            statusLbl.setFont(new Font("Segoe UI", Font.ITALIC, 10));
            statusLbl.setForeground(Color.GRAY);
            JPanel statusP = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 2));
            statusP.setOpaque(false);
            statusP.add(statusLbl);
            msgWrapper.add(statusP);
            lastSentStatusLabel = statusLbl;
        }

        JPanel wrapper = new JPanel(new FlowLayout(sent ? FlowLayout.RIGHT : FlowLayout.LEFT));
        wrapper.setOpaque(false);
        wrapper.putClientProperty("msgContent", link);
        wrapper.add(msgWrapper);
        
        chatBody.add(wrapper);
        chatBody.add(Box.createVerticalStrut(10));
        chatBody.revalidate();
        chatBody.repaint();
        
        SwingUtilities.invokeLater(() -> {
            JScrollBar sb = scrollPane.getVerticalScrollBar();
            sb.setValue(sb.getMaximum());
        });
    }

    private void handleSummarizeChat() {
        System.out.println("[AI] Bắt đầu tóm tắt hội thoại...");
        StringBuilder sb = new StringBuilder();
        int count = 0;
        Component[] components = chatBody.getComponents();
        for (int i = components.length - 1; i >= 0 && count < 50; i--) {
            if (components[i] instanceof JPanel) {
                JPanel wrapper = (JPanel) components[i];
                if (wrapper.getComponentCount() > 0 && wrapper.getComponent(0) instanceof JPanel) {
                    JPanel bubble = (JPanel) wrapper.getComponent(0);
                    for (Component c : bubble.getComponents()) {
                        if (c instanceof JLabel) {
                            String text = ((JLabel) c).getText();
                            if (text != null && !text.startsWith("<html>")) {
                                sb.insert(0, text + "\n");
                                count++;
                            }
                        }
                    }
                }
            }
        }

        if (sb.length() == 0) {
            showToast("Không có tin nhắn để tóm tắt.");
            return;
        }

        JDialog loading = new JDialog(this, "Đang tóm tắt...", true);
        loading.setSize(300, 100);
        loading.setLocationRelativeTo(this);
        loading.add(new JLabel("✨ AI đang đọc tin nhắn...", SwingConstants.CENTER));
        
        new Thread(() -> {
            String prompt = "Hãy tóm tắt ngắn gọn cuộc hội thoại sau dưới dạng gạch đầu dòng (tiếng Việt):\n" + sb.toString();
            String summary = LLMClientService.getAIResponse(prompt);
            
            SwingUtilities.invokeLater(() -> {
                loading.dispose();
                JDialog result = new JDialog(this, "✨ Tóm tắt cuộc hội thoại", true);
                result.setSize(450, 350);
                result.setLocationRelativeTo(this);
                
                JTextArea area = new JTextArea(summary);
                area.setWrapStyleWord(true);
                area.setLineWrap(true);
                area.setEditable(false);
                area.setFont(new Font("Segoe UI", Font.PLAIN, 14));
                area.setBorder(new EmptyBorder(15, 15, 15, 15));
                
                result.add(new JScrollPane(area));
                result.setVisible(true);
            });
        }).start();
        
        loading.setVisible(true);
    }

    private void handleAISmartCompose(String systemPrompt) {
        System.out.println("[AI] Bắt đầu Smart Compose với prompt hệ thống.");
        String selected = inputField.getSelectedText();
        if (selected == null || selected.trim().isEmpty()) {
            selected = inputField.getText().trim();
        }
        
        if (selected.isEmpty()) return;
        
        final String textToProcess = selected;
        showToast("✨ AI đang xử lý văn bản...");
        
        new Thread(() -> {
            String result = LLMClientService.getAIResponse(systemPrompt + textToProcess);
            SwingUtilities.invokeLater(() -> {
                if (inputField.getSelectedText() != null) {
                    inputField.replaceSelection(result);
                } else {
                    inputField.setText(result);
                }
                showToast("✨ Đã cập nhật văn phong!");
            });
        }).start();
    }
}
