package admin.additional;

import com.formdev.flatlaf.themes.FlatMacLightLaf;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class ShopManagement extends JPanel {

    private static final Color BG_COLOR = Color.decode("#F3F4F6");
    private static final Color PANEL_COLOR = Color.decode("#FFFFFF");
    private static final Color BORDER_COLOR = Color.decode("#E5E7EB");
    private static final Color PRICE_COLOR = Color.decode("#D97706"); // Orange

    public ShopManagement() {
        setLayout(new BorderLayout());
        setBackground(BG_COLOR);

        // Content Area with FlowLayout for wrapping items
        JPanel content = new JPanel(new FlowLayout(FlowLayout.LEFT, 25, 25));
        content.setBackground(BG_COLOR);
        content.setBorder(new EmptyBorder(10, 10, 10, 10));

        // Mock Items
        content.add(new ItemCard("Avatar Viền Vàng", "500 Coins", "👑"));
        content.add(new ItemCard("Theme Chat Tối", "1000 Coins", "🎨"));
        content.add(new ItemCard("Emoji VIP Pack", "200 Coins", "✨"));
        content.add(new ItemCard("Cửa sổ Chat Pro", "1500 Coins", "💎"));

        JScrollPane sp = new JScrollPane(content);
        sp.setBorder(null);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        add(sp, BorderLayout.CENTER);
    }

    static class ItemCard extends JPanel {
        public ItemCard(String name, String price, String icon) {
            setPreferredSize(new Dimension(220, 300));
            setBackground(PANEL_COLOR);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(new EmptyBorder(20, 20, 20, 20));

            // Icon
            JLabel ico = new JLabel(icon);
            ico.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 56));
            ico.setAlignmentX(Component.CENTER_ALIGNMENT);
            ico.setPreferredSize(new Dimension(0, 100));
            add(ico);
            add(Box.createVerticalStrut(15));

            // Name
            JLabel nl = new JLabel(name);
            nl.setFont(new Font("Segoe UI", Font.BOLD, 15));
            nl.setAlignmentX(Component.CENTER_ALIGNMENT);
            add(nl);
            add(Box.createVerticalStrut(8));

            // Price
            JLabel pl = new JLabel(price);
            pl.setForeground(PRICE_COLOR);
            pl.setFont(new Font("Segoe UI", Font.ITALIC, 14));
            pl.setAlignmentX(Component.CENTER_ALIGNMENT);
            add(pl);
            add(Box.createVerticalStrut(20));

            // Button
            JButton editBtn = new JButton("Chỉnh sửa");
            editBtn.setMaximumSize(new Dimension(120, 35));
            editBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
            editBtn.putClientProperty("JButton.buttonType", "roundRect");
            editBtn.setFocusPainted(false);
            add(editBtn);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
            g2.setColor(BORDER_COLOR);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 15, 15);
            g2.dispose();
        }
    }

    public static void main(String[] args) {
        JFrame frame = new JFrame("Shop Management");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1000, 700);
        frame.setLocationRelativeTo(null);
        
        FlatMacLightLaf.setup();
        frame.add(new ShopManagement());
        frame.setVisible(true);
    }
}
