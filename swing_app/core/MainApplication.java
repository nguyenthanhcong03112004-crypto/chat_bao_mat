package core;

import client.auth.LoginScreen;
import admin.dashboard.AdminMainFrame;
import com.formdev.flatlaf.themes.FlatMacLightLaf;
import javax.swing.*;
import java.awt.*;
import backend.controller.AuthController;
import backend.model.User;

/**
 * Lớp điều phối chính của ứng dụng.
 * Quản lý việc chuyển đổi giữa màn hình đăng nhập và các Dashboard tương ứng.
 */
public class MainApplication {

    private static LoginScreen loginScreen;
    private static client.auth.RegisterView registerView;
    private static client.auth.ForgotPasswordView forgotPasswordView;
    private static AuthController authController = new AuthController();

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FlatMacLightLaf.setup();
            showSplashScreen();
        });
    }

    private static void showSplashScreen() {
        // ... (giữ nguyên logic splash screen)
        JWindow splash = new JWindow();
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Color.decode("#111827"));
        content.setBorder(BorderFactory.createLineBorder(Color.decode("#3B82F6"), 2));

        JLabel title;
        java.net.URL logoUrl = MainApplication.class.getResource("/assets/logo.png");
        if (logoUrl != null) {
            ImageIcon logoIcon = new ImageIcon(
                    new ImageIcon(logoUrl).getImage().getScaledInstance(200, 200, Image.SCALE_SMOOTH));
            title = new JLabel(logoIcon, SwingConstants.CENTER);
        } else {
            title = new JLabel("🛡️ SecureMultiChat", SwingConstants.CENTER);
            title.setFont(new Font("Segoe UI", Font.BOLD, 36));
            title.setForeground(Color.WHITE);
        }
        content.add(title, BorderLayout.CENTER);

        JProgressBar progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setString("Khởi động hệ thống...");
        progressBar.setForeground(Color.decode("#3B82F6"));
        progressBar.setBackground(Color.decode("#1F2937"));
        progressBar.setBorderPainted(false);
        content.add(progressBar, BorderLayout.SOUTH);

        splash.setContentPane(content);
        splash.setSize(500, 300);
        splash.setLocationRelativeTo(null);
        splash.setOpacity(0.0f);
        splash.setVisible(true);

        Timer fadeInTimer = new Timer(30, null);
        fadeInTimer.addActionListener(e -> {
            float opacity = splash.getOpacity();
            if (opacity + 0.05f >= 1.0f) {
                splash.setOpacity(1.0f);
                ((Timer) e.getSource()).stop();
            } else {
                splash.setOpacity(opacity + 0.05f);
            }
        });
        fadeInTimer.start();

        new Thread(() -> {
            try {
                for (int i = 0; i <= 100; i += (Math.random() * 10 + 2)) {
                    Thread.sleep(150);
                    final int progress = Math.min(i, 100);
                    SwingUtilities.invokeLater(() -> {
                        progressBar.setValue(progress);
                        if (progress > 30 && progress < 60) {
                            progressBar.setString("Đang tải các Module bảo mật...");
                        } else if (progress >= 60 && progress < 90) {
                            progressBar.setString("Đang kết nối đến Máy chủ...");
                        } else if (progress >= 90) {
                            progressBar.setString("Hoàn tất!");
                        }
                    });
                }
                Thread.sleep(500);
                SwingUtilities.invokeLater(() -> {
                    Timer fadeOutTimer = new Timer(20, null);
                    fadeOutTimer.addActionListener(ev -> {
                        float currentOpacity = splash.getOpacity();
                        if (currentOpacity - 0.05f <= 0.0f) {
                            splash.setOpacity(0.0f);
                            ((Timer) ev.getSource()).stop();
                            splash.dispose();
                            showLogin();
                        } else {
                            splash.setOpacity(currentOpacity - 0.05f);
                        }
                    });
                    fadeOutTimer.start();
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    public static void showLogin() {
        if (loginScreen == null) {
            loginScreen = new LoginScreen("SecureMultiChat System");
            loginScreen.setLoginCallback((username, hashedPassword) -> {
                return handleClientLogin(username, hashedPassword);
            });
        }
        loginScreen.setVisible(true);
    }

    public static void showRegister() {
        if (registerView == null) {
            registerView = new client.auth.RegisterView();
            registerView.setRegisterCallback((email, passwordHash, userName, publicKey, encryptedPrivateKey) -> {
                return handleClientRegister(email, passwordHash, userName, publicKey, encryptedPrivateKey);
            });
        }
        registerView.setVisible(true);
    }

    public static void showForgotPassword() {
        if (forgotPasswordView == null) {
            forgotPasswordView = new client.auth.ForgotPasswordView();
        }
        forgotPasswordView.setVisible(true);
    }

    private static boolean handleClientLogin(String email, String rawPassword) {
        String hashedPassword = backend.util.SecurityUtils.hashPassword(rawPassword);
        User user = authController.login(email, hashedPassword);
        
        if (user != null) {
            loginScreen.dispose();
            if ("admin".equals(user.getRole())) {
                new AdminMainFrame().setVisible(true);
            } else {
                try {
                    java.security.PrivateKey privKey = backend.util.SecurityUtils.loadAndDecryptPrivateKey(email, rawPassword);
                    SessionManager.setSession(user.getId(), email, user.getUsername(), privKey);
                    new client.workspace.ClientMainChat().setVisible(true);
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(loginScreen, "Lỗi giải mã khóa bảo mật: " + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                    return false;
                }
            }
            return true;
        } else {
            JOptionPane.showMessageDialog(loginScreen, "Email hoặc mật khẩu không đúng!", "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
        return false;
    }
    public static boolean handleGoogleLogin(String googleId, String email, String name, String avatar) {
        User user = authController.loginWithGoogle(googleId, email, name, avatar);
        if (user != null) {
            if (loginScreen != null) loginScreen.dispose();
            if (registerView != null) registerView.dispose();
            
            // Generate keys if first time Google login
            if (user.getPublicKey() == null || user.getPublicKey().isEmpty()) {
                try {
                    java.security.KeyPair kp = backend.util.SecurityUtils.generateKeyPair();
                    String pubKey = backend.util.SecurityUtils.encodeKey(kp.getPublic());
                    String encPrivKey = backend.util.SecurityUtils.encryptPrivateKey(kp.getPrivate(), googleId);
                    user.setPublicKey(pubKey);
                    user.setEncryptedPrivateKey(encPrivKey);
                    authController.updateProfile(user);
                    backend.util.SecurityUtils.saveKeysToFile(email, pubKey, encPrivKey);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            
            try {
                java.security.PrivateKey privKey = backend.util.SecurityUtils.loadAndDecryptPrivateKey(email, googleId);
                SessionManager.setSession(user.getId(), email, user.getUsername(), privKey);
                new client.workspace.ClientMainChat().setVisible(true);
                return true;
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, "Lỗi đăng nhập Google (Bảo mật): " + e.getMessage());
            }
        }
        return false;
    }

    private static boolean handleClientRegister(String email, String passwordHash, String userName, String publicKey, String encryptedPrivateKey) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordHash);
        user.setUsername(userName);
        user.setPublicKey(publicKey);
        user.setEncryptedPrivateKey(encryptedPrivateKey);
        user.setRole("client");
        user.setStatus("offline");
        
        return authController.register(user);
    }
}
