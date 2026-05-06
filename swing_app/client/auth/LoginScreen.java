package client.auth;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.themes.FlatMacLightLaf;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import java.security.PrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;
import backend.util.Logger;

public class LoginScreen extends JFrame {
    private static final Color BG_COLOR = Color.decode("#F9FAFB");
    private static final Color PANEL_COLOR = Color.decode("#FFFFFF");
    private static final Color PRIMARY_COLOR = Color.decode("#3B82F6");
    private static final Color BORDER_COLOR = Color.decode("#E5E7EB");
    private static final Color TEXT_DARK = Color.decode("#374151");

public interface LoginCallback {
        boolean onLogin(String username, String password);
    }

    private LoginCallback loginCallback;

    public void setLoginCallback(LoginCallback callback) {
        this.loginCallback = callback;
    }


    public LoginScreen(String portalName) {
        setTitle(portalName + " Login - SecureMultiChat");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 750); // Frame to showcase centering
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_COLOR);

        // Center card using GridBagLayout
        setLayout(new GridBagLayout());

        LoginCard card = new LoginCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(420, 520));
        card.setBackground(PANEL_COLOR);
        card.setBorder(new EmptyBorder(50, 45, 50, 45));

        // Header Icon/Emoji
        JLabel icon = new JLabel(portalName.contains("Admin") ? "🛡️" : "💬");
        icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 48));
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(icon);
        card.add(Box.createVerticalStrut(15));

        // Title
        JLabel title = new JLabel(portalName);
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);
        card.add(Box.createVerticalStrut(10));

        JLabel sub = new JLabel("Chào mừng bạn quay trở lại");
        sub.setForeground(Color.GRAY);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(sub);
        card.add(Box.createVerticalStrut(35));

        // Inputs
        card.add(createLabel("Địa chỉ Email"));
        card.add(Box.createVerticalStrut(8));
        JTextField email = createField(false);
        email.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "example@email.com");
        card.add(email);
        card.add(Box.createVerticalStrut(20));

        card.add(createLabel("Mật khẩu"));
        card.add(Box.createVerticalStrut(8));
        JTextField pass = createField(true);
        pass.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "••••••••");
        card.add(pass);
        card.add(Box.createVerticalStrut(10));

        JPanel forgotPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        forgotPanel.setOpaque(false);
        forgotPanel.setMaximumSize(new Dimension(1000, 30));
        JButton forgotBtn = new JButton("Quên mật khẩu?");
        forgotBtn.setContentAreaFilled(false);
        forgotBtn.setBorderPainted(false);
        forgotBtn.setForeground(PRIMARY_COLOR);
        forgotBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        forgotBtn.putClientProperty(FlatClientProperties.STYLE, "margin: 0,0,0,0");
        forgotBtn.addActionListener(e -> {
            Logger.info("LoginScreen: Nút 'Quên mật khẩu' được nhấn.");
            dispose();
            core.MainApplication.showForgotPassword();
        });
        forgotPanel.add(forgotBtn);
        card.add(forgotPanel);
        card.add(Box.createVerticalStrut(15));

        // Sự kiện tự động xóa viền lỗi khi người dùng gõ lại thông tin
        javax.swing.event.DocumentListener clearErrorListener = new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                clear();
            }

            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                clear();
            }

            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                clear();
            }

            private void clear() {
                email.putClientProperty(FlatClientProperties.OUTLINE, null);
                pass.putClientProperty(FlatClientProperties.OUTLINE, null);
            }
        };
        email.getDocument().addDocumentListener(clearErrorListener);
        pass.getDocument().addDocumentListener(clearErrorListener);

        // Login Button
        JButton loginBtn = new JButton("Đăng nhập");
        loginBtn.setPreferredSize(new Dimension(0, 45));
        loginBtn.setMaximumSize(new Dimension(1000, 45));
        loginBtn.setBackground(PRIMARY_COLOR);
        loginBtn.setForeground(Color.WHITE);
        loginBtn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        loginBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12; border: 0,0,0,0");

        Runnable performLogin = () -> {
            if (!loginBtn.isEnabled())
                return;

            loginBtn.setEnabled(false);
            loginBtn.setText("Đang đăng nhập...");
            loginBtn.setCursor(new Cursor(Cursor.WAIT_CURSOR));

            Timer timer = new Timer(800, evt -> {
                Logger.info("LoginScreen: Đang thực hiện đăng nhập cho email: " + email.getText());
                if (loginCallback != null) {
                    try {
                        String rawPass = new String(((JPasswordField) pass).getPassword());
                        boolean success = loginCallback.onLogin(email.getText(), rawPass);
                        if (!success) {
                            Logger.info("LoginScreen: Đăng nhập thất bại cho email: " + email.getText());
                            email.putClientProperty(FlatClientProperties.OUTLINE, FlatClientProperties.OUTLINE_ERROR);
                            pass.putClientProperty(FlatClientProperties.OUTLINE, FlatClientProperties.OUTLINE_ERROR);
                            JOptionPane.showMessageDialog(this, "Sai email hoặc mật khẩu!", "Lỗi đăng nhập", JOptionPane.ERROR_MESSAGE);
                        } else {
                            Logger.info("LoginScreen: Đăng nhập thành công cho email: " + email.getText());
                        }
                    } catch (Exception ex) {
                        Logger.error("LoginScreen: Lỗi không xác định trong quá trình đăng nhập", ex);
                        JOptionPane.showMessageDialog(this, "Đã xảy ra lỗi: " + ex.getMessage(), "Lỗi hệ thống", JOptionPane.ERROR_MESSAGE);
                    }
                    // Phục hồi UI sau khi xử lý xong Callback
                    loginBtn.setEnabled(true);
                    loginBtn.setText("Đăng nhập");
                    loginBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
                }
            });
            timer.setRepeats(false);
            timer.start();
        };
        loginBtn.addActionListener(e -> performLogin.run());
        pass.addActionListener(e -> performLogin.run()); // Hỗ trợ nhấn Enter để Đăng nhập
        card.add(loginBtn);
        card.add(Box.createVerticalStrut(12));

        // Google Login Button
        JButton googleBtn = new JButton("Đăng nhập bằng Google");
        googleBtn.setPreferredSize(new Dimension(0, 45));
        googleBtn.setMaximumSize(new Dimension(1000, 45));
        googleBtn.setBackground(Color.WHITE);
        googleBtn.setForeground(TEXT_DARK);
        googleBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        googleBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 12; borderColor: #E5E7EB; border: 1,1,1,1");
        
        googleBtn.addActionListener(e -> {
            backend.util.Logger.info("LoginScreen: Ng\u01b0\u1eddi d\u00f9ng b\u1ea5m n\u00fat \u0110\u0103ng nh\u1eadp Google.");
            new Thread(() -> {
                try {
                    com.google.api.services.oauth2.model.Userinfo userInfo = backend.util.GoogleOAuthService.authenticate();
                    if (userInfo != null) {
                        backend.util.Logger.info("LoginScreen: Nh\u1eadn \u0111\u01b0\u1ee3c userInfo t\u1eeb Google. Email: " + userInfo.getEmail());
                        SwingUtilities.invokeLater(() -> {
                            boolean success = core.MainApplication.handleGoogleLogin(
                                userInfo.getId(), userInfo.getEmail(), userInfo.getName(), userInfo.getPicture());
                            if (!success) {
                                backend.util.Logger.error("LoginScreen: core.MainApplication.handleGoogleLogin tr\u1ea3 v\u1ec1 false.", null);
                                JOptionPane.showMessageDialog(this, "\u0110\u0103ng nh\u1eadp Google th\u1ea5t b\u1ea1i!", "L\u1ed7i", JOptionPane.ERROR_MESSAGE);
                            }
                        });
                    } else {
                        backend.util.Logger.error("LoginScreen: GoogleOAuthService.authenticate tr\u1ea3 v\u1ec1 null.", null);
                    }
                } catch (Throwable ex) {
                    backend.util.Logger.error("LoginScreen: L\u1ed6I NGHI\u1ec0M TR\u1eccNG trong lu\u1ed3ng OAuth", (ex instanceof Exception ? (Exception)ex : new Exception(ex.toString())));
                    SwingUtilities.invokeLater(() -> 
                        JOptionPane.showMessageDialog(this, "L\u1ed7i OAuth: " + ex.getMessage(), "L\u1ed7i", JOptionPane.ERROR_MESSAGE));
                }
            }).start();
        });
        card.add(googleBtn);
        card.add(Box.createVerticalStrut(20));

        // 5. Redirect to Register
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        footer.setOpaque(false);
        footer.setMaximumSize(new Dimension(1000, 30));
        
        JLabel noAcc = new JLabel("Chưa có tài khoản?");
        noAcc.setForeground(TEXT_DARK);
        noAcc.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        
        JButton regBtn = new JButton("Đăng ký ngay");
        regBtn.setForeground(PRIMARY_COLOR);
        regBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        regBtn.setContentAreaFilled(false);
        regBtn.setBorderPainted(false);
        regBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        regBtn.putClientProperty(FlatClientProperties.STYLE, "margin: 0,0,0,0");
        regBtn.addActionListener(e -> {
            Logger.info("LoginScreen: Chuyển hướng sang trang Đăng ký.");
            dispose();
            core.MainApplication.showRegister();
        });
        
        footer.add(noAcc);
        footer.add(regBtn);
        card.add(footer);

        add(card);
    }

    private JLabel createLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(TEXT_DARK);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private JTextField createField(boolean isPassword) {
        JTextField f = isPassword ? new JPasswordField() : new JTextField();
        f.setPreferredSize(new Dimension(0, 45));
        f.setMaximumSize(new Dimension(1000, 45));
        f.setBackground(BG_COLOR);
        String style = "arc: 12; margin: 0,15,0,15";
        if (isPassword)
            style += "; showRevealButton: true";
        f.putClientProperty(FlatClientProperties.STYLE, style);
        f.setAlignmentX(Component.LEFT_ALIGNMENT);
        return f;
    }

    // Login Card with Drop Shadow and Rounded Corners
    static class LoginCard extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Draw simple shadow
            g2.setColor(new Color(0, 0, 0, 15));
            g2.fillRoundRect(5, 5, getWidth() - 5, getHeight() - 5, 20, 20);

            // Draw white card
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth() - 5, getHeight() - 5, 20, 20);
            g2.dispose();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FlatMacLightLaf.setup();
            // Test with Client portal
            new LoginScreen("SecureChat").setVisible(true);
        });
    }
}
