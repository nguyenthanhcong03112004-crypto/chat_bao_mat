package client.auth;

import backend.util.Logger;

import java.security.NoSuchAlgorithmException;
import backend.model.User;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.MessageDigest;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.Socket;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public class RegisterView extends JFrame {

    private static final Color BG_COLOR = Color.decode("#F3F4F6");
    private static final Color PANEL_COLOR = Color.decode("#FFFFFF");
    private static final Color PRIMARY_COLOR = Color.decode("#3B82F6");
    private static final Color BORDER_COLOR = Color.decode("#E5E7EB");
    private static final Color TEXT_GRAY = Color.decode("#6B7280");

    private JLabel avatarPreview;
    private File selectedAvatarFile = null;

    public interface RegisterCallback {
        boolean onRegister(String email, String password, String userName, String publicKey,
                String encryptedPrivateKey);
    }

    private RegisterCallback registerCallback;

    public void setRegisterCallback(RegisterCallback callback) {
        this.registerCallback = callback;
    }

    public RegisterView() {
        setTitle("Đăng ký tài khoản - SecureMultiChat");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(450, 700);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_COLOR);

        JPanel mainPanel = new JPanel(new GridBagLayout());
        mainPanel.setOpaque(false);

        // Form Container
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(PANEL_COLOR);
        card.setBorder(new EmptyBorder(30, 40, 30, 40));
        card.putClientProperty(FlatClientProperties.STYLE, "arc: 24");
        card.setPreferredSize(new Dimension(380, 600));

        // 1. Tiêu đề
        JLabel title = new JLabel("Tạo tài khoản mới");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);
        card.add(Box.createVerticalStrut(25));

        // 2. Khu vực Preview Avatar
        JPanel avatarPanel = new JPanel(new BorderLayout());
        avatarPanel.setOpaque(false);
        avatarPanel.setMaximumSize(new Dimension(100, 100));
        avatarPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        avatarPreview = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Nếu chưa có ảnh, vẽ placeholder mặc định
                if (getIcon() == null) {
                    g2.setColor(Color.decode("#E2E8F0"));
                    g2.fill(new Ellipse2D.Double(0, 0, getWidth(), getHeight()));
                    g2.setColor(TEXT_GRAY);
                    g2.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 40));
                    FontMetrics fm = g2.getFontMetrics();
                    String text = "👤";
                    int x = (getWidth() - fm.stringWidth(text)) / 2;
                    int y = ((getHeight() - fm.getHeight()) / 2) + fm.getAscent();
                    g2.drawString(text, x, y);
                } else {
                    super.paintComponent(g2);
                }
                g2.dispose();
            }
        };
        avatarPreview.setPreferredSize(new Dimension(100, 100));
        avatarPreview.setHorizontalAlignment(SwingConstants.CENTER);
        avatarPreview.setCursor(new Cursor(Cursor.HAND_CURSOR));
        avatarPreview.setToolTipText("Nhấn để tải ảnh đại diện lên");
        avatarPreview.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                Logger.info("RegisterView: Nhấn vào ảnh đại diện để tải lên.");
                handleAvatarUpload();
            }
        });

        avatarPanel.add(avatarPreview, BorderLayout.CENTER);
        card.add(avatarPanel);
        card.add(Box.createVerticalStrut(10));

        JLabel uploadLbl = new JLabel("Tải ảnh đại diện (Tùy chọn)");
        uploadLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        uploadLbl.setForeground(PRIMARY_COLOR);
        uploadLbl.setCursor(new Cursor(Cursor.HAND_CURSOR));
        uploadLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        uploadLbl.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                Logger.info("RegisterView: Nhấn nhãn 'Tải ảnh đại diện'.");
                handleAvatarUpload();
            }
        });
        card.add(uploadLbl);
        card.add(Box.createVerticalStrut(30));

        // 3. Các Input Form
        card.add(createInputLabel("Họ và tên"));
        JTextField nameField = createInputField("Nhập họ và tên...");
        card.add(nameField);
        card.add(Box.createVerticalStrut(15));

        card.add(createInputLabel("Địa chỉ Email"));
        JTextField emailField = createInputField("name@example.com");
        card.add(emailField);
        card.add(Box.createVerticalStrut(15));

        card.add(createInputLabel("Mật khẩu"));
        JPasswordField pf1 = new JPasswordField();
        pf1.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập mật khẩu...");
        pf1.putClientProperty(FlatClientProperties.STYLE, "arc: 10; margin: 5,15,5,15; showRevealButton: true");
        pf1.setMaximumSize(new Dimension(400, 40));
        card.add(pf1);
        card.add(Box.createVerticalStrut(5));

        // Thanh đo độ mạnh mật khẩu
        JPanel strengthPanel = new JPanel(new BorderLayout(10, 0));
        strengthPanel.setOpaque(false);
        strengthPanel.setMaximumSize(new Dimension(400, 20));

        JProgressBar strengthBar = new JProgressBar(0, 100);
        strengthBar.setPreferredSize(new Dimension(250, 4));
        strengthBar.putClientProperty(FlatClientProperties.STYLE, "arc: 5");
        strengthBar.setValue(0);

        JLabel strengthLabel = new JLabel(" ");
        strengthLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        strengthLabel.setPreferredSize(new Dimension(70, 20));

        strengthPanel.add(strengthBar, BorderLayout.CENTER);
        strengthPanel.add(strengthLabel, BorderLayout.EAST);

        pf1.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                updateStrength();
            }

            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                updateStrength();
            }

            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                updateStrength();
            }

            private void updateStrength() {
                String pw = new String(pf1.getPassword());
                if (pw.isEmpty()) {
                    strengthBar.setValue(0);
                    strengthLabel.setText(" ");
                    return;
                }
                int score = 0;
                if (pw.length() >= 8)
                    score++;
                if (pw.matches(".*[A-Z].*"))
                    score++;
                if (pw.matches(".*[a-z].*"))
                    score++;
                if (pw.matches(".*\\d.*"))
                    score++;
                if (pw.matches(".*[^a-zA-Z0-9].*"))
                    score++; // Ký tự đặc biệt

                if (pw.length() < 6) {
                    strengthBar.setValue(30);
                    strengthBar.setForeground(Color.decode("#EF4444")); // Đỏ
                    strengthLabel.setText("Yếu");
                    strengthLabel.setForeground(Color.decode("#EF4444"));
                } else if (score < 4) {
                    strengthBar.setValue(65);
                    strengthBar.setForeground(Color.decode("#F59E0B")); // Cam
                    strengthLabel.setText("Trung bình");
                    strengthLabel.setForeground(Color.decode("#F59E0B"));
                } else {
                    strengthBar.setValue(100);
                    strengthBar.setForeground(Color.decode("#10B981")); // Xanh lá
                    strengthLabel.setText("Mạnh");
                    strengthLabel.setForeground(Color.decode("#10B981"));
                }
            }
        });

        card.add(strengthPanel);
        card.add(Box.createVerticalStrut(10));

        card.add(createInputLabel("Xác nhận Mật khẩu"));
        JPasswordField pf2 = new JPasswordField();
        pf2.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập lại mật khẩu...");
        pf2.putClientProperty(FlatClientProperties.STYLE, "arc: 10; margin: 5,15,5,15; showRevealButton: true");
        pf2.setMaximumSize(new Dimension(400, 40));
        card.add(pf2);
        card.add(Box.createVerticalStrut(30));

        // 4. Nút Action
        JButton registerBtn = new JButton("ĐĂNG KÝ");
        registerBtn.setBackground(PRIMARY_COLOR);
        registerBtn.setForeground(Color.WHITE);
        registerBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        registerBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        registerBtn.setMaximumSize(new Dimension(400, 45));
        registerBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        registerBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12");

        registerBtn.addActionListener(e -> {
            if (nameField.getText().trim().isEmpty() || emailField.getText().trim().isEmpty() ||
                    String.valueOf(pf1.getPassword()).isEmpty() || String.valueOf(pf2.getPassword()).isEmpty()) {
                JOptionPane.showMessageDialog(this, "Vui lòng nhập đầy đủ thông tin!", "Cảnh báo",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }

            String email = emailField.getText().trim();
            String emailRegex = "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$";
            if (!email.matches(emailRegex)) {
                JOptionPane.showMessageDialog(this, "Định dạng email không hợp lệ!\n(Ví dụ: name@example.com)", "Lỗi",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            String pw = String.valueOf(pf1.getPassword());
            int score = 0;
            if (pw.length() >= 8)
                score++;
            if (pw.matches(".*[A-Z].*"))
                score++;
            if (pw.matches(".*[a-z].*"))
                score++;
            if (pw.matches(".*\\d.*"))
                score++;
            if (pw.matches(".*[^a-zA-Z0-9].*"))
                score++; // Ký tự đặc biệt

            if (pw.length() < 6 || score < 4) {
                JOptionPane.showMessageDialog(this,
                        "Mật khẩu chưa đủ mạnh!\nVui lòng sử dụng ít nhất 8 ký tự, bao gồm chữ hoa, chữ thường, số và ký tự đặc biệt.",
                        "Bảo mật", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (!String.valueOf(pf1.getPassword()).equals(String.valueOf(pf2.getPassword()))) {
                JOptionPane.showMessageDialog(this, "Mật khẩu xác nhận không khớp!", "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // Bắt đầu hiệu ứng Loading
            registerBtn.setEnabled(false);
            registerBtn.setText("Đang xử lý...");
            registerBtn.setCursor(new Cursor(Cursor.WAIT_CURSOR));

            Timer timer = new Timer(1000, evt -> {
                Logger.info("RegisterView: Bắt đầu xử lý đăng ký cho email: " + email);
                // Tự động tạo bộ khóa RSA sau khi đăng ký thành công
                KeyPair pair = generateRSAKeyPair();
                if (pair == null) {
                    Logger.error("RegisterView: Lỗi tạo bộ khóa RSA cho " + email, null);
                    JOptionPane.showMessageDialog(this, "Lỗi tạo bộ khóa bảo mật. Vui lòng thử lại!", "Lỗi",
                            JOptionPane.ERROR_MESSAGE);
                    registerBtn.setEnabled(true);
                    registerBtn.setText("ĐĂNG KÝ");
                    return;
                }

                String pubKeyStr = Base64.getEncoder().encodeToString(pair.getPublic().getEncoded());
                String encryptedPrivKeyStr = "";
                try {
                    encryptedPrivKeyStr = encryptPrivateKeyWithAES(pair.getPrivate().getEncoded(), pw);
                } catch (Exception ex) {
                    Logger.error("RegisterView: Lỗi mã hóa Private Key cho " + email, ex);
                    JOptionPane.showMessageDialog(this, "Lỗi mã hóa khóa riêng tư: " + ex.getMessage(), "Lỗi",
                            JOptionPane.ERROR_MESSAGE);
                    registerBtn.setEnabled(true);
                    registerBtn.setText("ĐĂNG KÝ");
                    return;
                }

                if (registerCallback != null) {
                    try {
                        boolean success = registerCallback.onRegister(email, hashPassword(pw), nameField.getText(),
                                pubKeyStr, encryptedPrivKeyStr);
                        if (success) {
                            Logger.info("RegisterView: Đăng ký thành công cho email: " + email);
                            saveKeystoreLocally(email, pubKeyStr, encryptedPrivKeyStr);
                            JOptionPane.showMessageDialog(this,
                                    "Đăng ký tài khoản thành công!\nĐã khởi tạo bộ khóa RSA-2048 cho mã hóa đầu cuối.",
                                    "Thông báo",
                                    JOptionPane.INFORMATION_MESSAGE);
                            dispose();
                            core.MainApplication.showLogin();
                        } else {
                            Logger.info("RegisterView: Đăng ký thất bại cho email: " + email
                                    + " (Email có thể đã tồn tại)");
                            JOptionPane.showMessageDialog(this, "Đăng ký thất bại. Email có thể đã tồn tại.", "Lỗi",
                                    JOptionPane.ERROR_MESSAGE);
                            registerBtn.setEnabled(true);
                            registerBtn.setText("ĐĂNG KÝ");
                            registerBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
                        }
                    } catch (Exception ex) {
                        Logger.error("RegisterView: Lỗi ngoại lệ trong quá trình đăng ký", ex);
                        JOptionPane.showMessageDialog(this, "Lỗi hệ thống: " + ex.getMessage(), "Lỗi",
                                JOptionPane.ERROR_MESSAGE);
                        registerBtn.setEnabled(true);
                        registerBtn.setText("ĐĂNG KÝ");
                    }
                }
            });
            timer.setRepeats(false);
            timer.start();
        });

        card.add(registerBtn);
        card.add(Box.createVerticalStrut(12));

        // Google Register Button
        JButton googleBtn = new JButton("Đăng ký bằng Google");
        googleBtn.setPreferredSize(new Dimension(0, 45));
        googleBtn.setMaximumSize(new Dimension(1000, 45));
        googleBtn.setBackground(Color.WHITE);
        googleBtn.setForeground(Color.decode("#374151"));
        googleBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        googleBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12; borderColor: #E5E7EB; border: 1,1,1,1");
        
        googleBtn.addActionListener(e -> {
            new Thread(() -> {
                try {
                    com.google.api.services.oauth2.model.Userinfo userInfo = backend.util.GoogleOAuthService.authenticate();
                    if (userInfo != null) {
                        SwingUtilities.invokeLater(() -> {
                            boolean success = core.MainApplication.handleGoogleLogin(
                                userInfo.getId(), userInfo.getEmail(), userInfo.getName(), userInfo.getPicture());
                            if (!success) {
                                JOptionPane.showMessageDialog(this, "Đăng ký Google thất bại!", "Lỗi", JOptionPane.ERROR_MESSAGE);
                            }
                        });
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    SwingUtilities.invokeLater(() -> 
                        JOptionPane.showMessageDialog(this, "Lỗi OAuth: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE));
                }
            }).start();
        });
        card.add(googleBtn);
        card.add(Box.createVerticalStrut(15));

        // Điều hướng Đăng nhập
        JPanel loginRedirectPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        loginRedirectPanel.setOpaque(false);
        JLabel textLbl = new JLabel("Đã có tài khoản?");
        textLbl.setForeground(TEXT_GRAY);
        JButton loginBtn = new JButton("Đăng nhập");
        loginBtn.setForeground(PRIMARY_COLOR);
        loginBtn.setContentAreaFilled(false);
        loginBtn.setBorderPainted(false);
        loginBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        loginBtn.putClientProperty(FlatClientProperties.STYLE, "margin: 0,0,0,0");

        loginBtn.addActionListener(e -> {
            Logger.info("RegisterView: Nhấn nút chuyển hướng 'Đăng nhập'.");
            dispose();
            core.MainApplication.showLogin();
        });

        loginRedirectPanel.add(textLbl);
        loginRedirectPanel.add(loginBtn);
        card.add(loginRedirectPanel);

        mainPanel.add(card);
        add(mainPanel);
    }

    private KeyPair generateRSAKeyPair() {
        try {
            KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
            keyGen.initialize(2048);
            return keyGen.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            return null;
        }
    }

    private void saveKeystoreLocally(String userEmail, String pubKeyStr, String encryptedPrivKeyStr) {
        try {
            String jsonOutput = String.format(
                    "{\n  \"email\": \"%s\",\n  \"publicKey\": \"%s\",\n  \"encryptedPrivateKey\": \"%s\"\n}",
                    userEmail, pubKeyStr, encryptedPrivKeyStr);

            String safeEmail = userEmail.replaceAll("[^a-zA-Z0-9.-]", "_");
            String fileName = "keystore_" + safeEmail + ".json";
            java.nio.file.Files.write(java.nio.file.Paths.get(fileName),
                    jsonOutput.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            System.out.println("Đã lưu tệp keystore tại: " + fileName);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String encryptPrivateKeyWithAES(byte[] privateKeyBytes, String password) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] keyBytes = md.digest(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        SecretKeySpec secretKey = new SecretKeySpec(keyBytes, "AES");

        byte[] iv = new byte[16];
        new SecureRandom().nextBytes(iv);
        IvParameterSpec ivSpec = new IvParameterSpec(iv);

        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivSpec);
        byte[] encryptedBytes = cipher.doFinal(privateKeyBytes);

        byte[] combined = new byte[iv.length + encryptedBytes.length];
        System.arraycopy(iv, 0, combined, 0, iv.length);
        System.arraycopy(encryptedBytes, 0, combined, iv.length, encryptedBytes.length);

        return Base64.getEncoder().encodeToString(combined);
    }

    private String hashPassword(String password) {
        return backend.util.SecurityUtils.hashPassword(password);
    }

    private void handleAvatarUpload() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Chọn ảnh đại diện");
        fileChooser.setFileFilter(new FileNameExtensionFilter("Image Files", "jpg", "png", "jpeg"));

        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            selectedAvatarFile = fileChooser.getSelectedFile();
            try {
                ImageIcon circularIcon = createCircularIcon(selectedAvatarFile.getAbsolutePath(), 100);
                if (circularIcon != null) {
                    avatarPreview.setIcon(circularIcon);
                } else {
                    JOptionPane.showMessageDialog(this, "Định dạng file không được hỗ trợ!", "Lỗi tải ảnh",
                            JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Không thể xử lý ảnh!", "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private ImageIcon createCircularIcon(String imagePath, int size) {
        Image img = new ImageIcon(imagePath).getImage();
        BufferedImage circleBuffer = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = circleBuffer.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        // Vẽ hình tròn làm mặt nạ (mask) và cắt ảnh theo hình tròn
        g2.fillOval(0, 0, size, size);
        g2.setComposite(AlphaComposite.SrcIn);
        g2.drawImage(img, 0, 0, size, size, null);
        g2.dispose();
        return new ImageIcon(circleBuffer);
    }

    private JLabel createInputLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(TEXT_GRAY);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private JTextField createInputField(String placeholder) {
        JTextField f = new JTextField();
        f.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        f.putClientProperty(FlatClientProperties.STYLE, "arc: 10; margin: 5,15,5,15");
        f.setMaximumSize(new Dimension(400, 40));
        return f;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FlatLightLaf.setup();
            new RegisterView().setVisible(true);
        });
    }
}