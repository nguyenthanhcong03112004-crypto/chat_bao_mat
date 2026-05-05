package client.modals;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.FlatDarkLaf;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class InventoryPanel extends JDialog {

    public InventoryPanel(JFrame parent) {
        super(parent, "Tủ đồ cá nhân", true);
        setSize(750, 550);
        setLocationRelativeTo(parent);
        getContentPane().setBackground(UIManager.getColor("Panel.background"));
        setLayout(new BorderLayout());

        // --- HEADER ---
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UIManager.getColor("List.background"));
        header.setBorder(new EmptyBorder(15, 20, 15, 20));

        JLabel title = new JLabel("Tủ đồ của tôi (Inventory)");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        header.add(title, BorderLayout.WEST);

        JButton closeBtn = new JButton("✖ Đóng");
        closeBtn.setContentAreaFilled(false);
        closeBtn.setBorderPainted(false);
        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtn.setForeground(Color.GRAY);
        closeBtn.addActionListener(e -> dispose());
        header.add(closeBtn, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);

        // --- TABS (Phân loại vật phẩm) ---
        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(UIManager.getColor("List.background"));
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 13));
        tabs.setFocusable(false);

        tabs.addTab("Avatar VIP", createItemGrid(new String[][] {
                { "Avatar Viền Vàng", "👑", "true" },
                { "Avatar Hacker", "🕵️", "false" },
                { "Avatar Khủng Long", "🦖", "false" }
        }));

        tabs.addTab("Theme & Giao diện", createItemGrid(new String[][] {
                { "Theme Mặc Định", "🎨", "true" },
                { "Dark Mode Pro", "🌙", "false" },
                { "Mùa Xuân", "🌸", "false" }
        }));

        add(tabs, BorderLayout.CENTER);
    }

    private JScrollPane createItemGrid(String[][] itemsData) {
        JPanel grid = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 20));
        grid.setBackground(UIManager.getColor("Panel.background"));

        for (String[] data : itemsData) {
            grid.add(createItemCard(data[0], data[1], Boolean.parseBoolean(data[2])));
        }

        JScrollPane sp = new JScrollPane(grid);
        sp.setBorder(null);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    private JPanel createItemCard(String name, String icon, boolean isEquipped) {
        JPanel card = new JPanel();
        card.setPreferredSize(new Dimension(180, 220));
        card.setBackground(UIManager.getColor("List.background"));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(15, 15, 15, 15));
        card.putClientProperty(FlatClientProperties.STYLE, "arc: 15");

        JLabel ico = new JLabel(icon);
        ico.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 48));
        ico.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(Box.createVerticalStrut(10));
        card.add(ico);
        card.add(Box.createVerticalStrut(20));

        JLabel nl = new JLabel(name);
        nl.setFont(new Font("Segoe UI", Font.BOLD, 14));
        nl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(nl);
        card.add(Box.createVerticalStrut(20));

        JButton actionBtn = new JButton(isEquipped ? "Đang dùng" : "Trang bị");
        actionBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        actionBtn.setFocusPainted(false);
        actionBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        actionBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10");
        actionBtn.setBackground(isEquipped ? Color.decode("#10B981") : UIManager.getColor("Component.accentColor"));
        actionBtn.setForeground(Color.WHITE);

        actionBtn.addActionListener(e -> {
            if (!isEquipped) {
                playSuccessSound();
                JOptionPane.showMessageDialog(this, "Đã trang bị thành công: " + name);
                actionBtn.setText("Đang dùng");
                actionBtn.setBackground(Color.decode("#10B981"));
                // (Logic Backend thực tế để huỷ trang bị item cũ sẽ được bổ sung ở đây)

                // Logic đổi Theme Dark/Light
                if (name.contains("Dark Mode")) {
                    try {
                        UIManager.setLookAndFeel(new FlatDarkLaf());
                        for (Window w : Window.getWindows()) {
                            SwingUtilities.updateComponentTreeUI(w);
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                } else if (name.contains("Theme Mặc Định")) {
                    try {
                        UIManager.setLookAndFeel(new FlatLightLaf());
                        for (Window w : Window.getWindows()) {
                            SwingUtilities.updateComponentTreeUI(w);
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
            }
        });

        card.add(actionBtn);
        return card;
    }

    /**
     * Hiệu ứng âm thanh "Ting" nhẹ nhàng báo hiệu thành công bằng Java Sound API
     */
    private void playSuccessSound() {
        new Thread(() -> {
            try {
                byte[] buf = new byte[4000]; // 0.5s ở tần số lấy mẫu 8000Hz
                for (int i = 0; i < buf.length; i++) {
                    double angle = i / (8000.0 / 1200.0) * 2.0 * Math.PI; // Tần số âm 1200Hz
                    buf[i] = (byte) (Math.sin(angle) * 100 * Math.exp(-i / 800.0)); // Kỹ thuật Fade out mượt mà
                }
                javax.sound.sampled.AudioFormat af = new javax.sound.sampled.AudioFormat(8000f, 8, 1, true, false);
                javax.sound.sampled.SourceDataLine sdl = javax.sound.sampled.AudioSystem.getSourceDataLine(af);
                sdl.open(af);
                sdl.start();
                sdl.write(buf, 0, buf.length);
                sdl.drain();
                sdl.close();
            } catch (Exception ex) {
            }
        }).start();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FlatLightLaf.setup();
            new InventoryPanel(null).setVisible(true);
        });
    }
}