package client.auth;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class ForgotPasswordView extends JFrame {

    private static final Color BG_COLOR = Color.decode("#F3F4F6");
    private static final Color PANEL_COLOR = Color.decode("#FFFFFF");
    private static final Color PRIMARY_COLOR = Color.decode("#3B82F6");
    private static final Color BORDER_COLOR = Color.decode("#E5E7EB");
    private static final Color TEXT_GRAY = Color.decode("#6B7280");

    public ForgotPasswordView() {
        setTitle("Quên mật khẩu - SecureMultiChat");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(450, 450);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_COLOR);

        JPanel mainPanel = new JPanel(new GridBagLayout());
        mainPanel.setOpaque(false);

        JPanel card = new JPanel();
        card.setBackground(PANEL_COLOR);
        card.putClientProperty(FlatClientProperties.STYLE, "arc: 24");
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(40, 40, 40, 40));
        card.setPreferredSize(new Dimension(380, 360));

        JLabel title = new JLabel("Quên mật khẩu?");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);
        card.add(Box.createVerticalStrut(10));

        JLabel desc = new JLabel("<html><center>Nhập email của bạn để nhận liên kết đặt lại mật khẩu.</center></html>");
        desc.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        desc.setForeground(TEXT_GRAY);
        desc.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(desc);
        card.add(Box.createVerticalStrut(30));

        JTextField emailField = new JTextField("email@example.com");
        emailField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                new EmptyBorder(10, 15, 10, 15)));
        emailField.setMaximumSize(new Dimension(400, 45));
        card.add(emailField);
        card.add(Box.createVerticalStrut(25));

        JButton sendBtn = new JButton("Gửi yêu cầu");
        sendBtn.setBackground(PRIMARY_COLOR);
        sendBtn.setForeground(Color.WHITE);
        sendBtn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        sendBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        sendBtn.setMaximumSize(new Dimension(400, 50));

        sendBtn.addActionListener(e -> {
            String email = emailField.getText().trim();
            // Biểu thức chính quy (Regex) kiểm tra chuẩn định dạng Email
            String emailRegex = "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$";

            if (email.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Vui lòng nhập địa chỉ email!", "Cảnh báo",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!email.matches(emailRegex)) {
                JOptionPane.showMessageDialog(this, "Định dạng email không hợp lệ!\n(Ví dụ: name@example.com)", "Lỗi",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            // Bắt đầu hiệu ứng Loading
            sendBtn.setEnabled(false);
            sendBtn.setText("Đang gửi...");
            sendBtn.setCursor(new Cursor(Cursor.WAIT_CURSOR));

            Timer timer = new Timer(1000, evt -> {
                JOptionPane.showMessageDialog(this,
                        "Đã gửi email khôi phục thành công tới:\n" + email + "\nVui lòng kiểm tra hộp thư của bạn.",
                        "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                sendBtn.setEnabled(true);
                sendBtn.setText("Gửi yêu cầu");
                sendBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            });
            timer.setRepeats(false);
            timer.start();
        });

        card.add(sendBtn);
        card.add(Box.createVerticalStrut(15));

        JPanel backPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        backPanel.setOpaque(false);
        JButton backBtn = new JButton("Quay lại đăng nhập");
        backBtn.setContentAreaFilled(false);
        backBtn.setBorderPainted(false);
        backBtn.setForeground(PRIMARY_COLOR);
        backBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        backBtn.putClientProperty(FlatClientProperties.STYLE, "margin: 0,0,0,0");
        backBtn.addActionListener(e -> {
            dispose();
            core.MainApplication.showLogin();
        });
        backPanel.add(backBtn);
        card.add(backPanel);

        mainPanel.add(card);
        add(mainPanel);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FlatLightLaf.setup();
            new ForgotPasswordView().setVisible(true);
        });
    }
}
