package admin.additional;

import com.formdev.flatlaf.FlatLightLaf;
import admin.dashboard.AdminDashboardView;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class ShopManagementView extends JFrame {

    public ShopManagementView() {
        setTitle("Quản lý Cửa hàng - Admin");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.add(AdminDashboardView.createAdminSidebar("Cửa hàng"), BorderLayout.WEST);

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Color.decode("#F3F4F6"));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setPreferredSize(new Dimension(0, 72));
        header.setBorder(new EmptyBorder(0, 30, 0, 30));
        header.add(new JLabel("Quản lý Cửa hàng & Vật phẩm"), BorderLayout.WEST);
        content.add(header, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(2, 3, 20, 20));
        grid.setOpaque(false);
        grid.setBorder(new EmptyBorder(30, 30, 30, 30));
        grid.add(createItemCard("Avatar Viền Vàng", "500 Coins", "👑"));
        grid.add(createItemCard("Theme Chat Tối", "1000 Coins", "🎨"));
        grid.add(createItemCard("Emoji VIP", "200 Coins", "✨"));

        content.add(grid, BorderLayout.CENTER);
        mainPanel.add(content, BorderLayout.CENTER);
        add(mainPanel);
    }

    private JPanel createItemCard(String name, String price, String icon) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(new EmptyBorder(20, 20, 20, 20));
        JLabel iconL = new JLabel(icon); iconL.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 48));
        iconL.setHorizontalAlignment(SwingConstants.CENTER);
        card.add(iconL, BorderLayout.CENTER);
        JPanel info = new JPanel(new GridLayout(2, 1));
        info.setOpaque(false);
        JLabel nl = new JLabel(name); nl.setHorizontalAlignment(SwingConstants.CENTER); nl.setFont(new Font("Segoe UI", Font.BOLD, 14));
        JLabel pl = new JLabel(price); pl.setHorizontalAlignment(SwingConstants.CENTER); pl.setForeground(Color.decode("#D97706"));
        info.add(nl); info.add(pl);
        card.add(info, BorderLayout.SOUTH);
        return card;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> { FlatLightLaf.setup(); new ShopManagementView().setVisible(true); });
    }
}
