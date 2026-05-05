package admin.management;

import com.formdev.flatlaf.themes.FlatMacLightLaf;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;

public class ModernTableView extends JPanel {

    private static final Color PANEL_COLOR = Color.decode("#FFFFFF");
    private static final Color BORDER_COLOR = Color.decode("#E5E7EB");
    private static final Color HEADER_BG = Color.decode("#F9FAFB");
    private static final Color TEXT_DARK = Color.decode("#374151");

    public ModernTableView(String[] columns, Object[][] data) {
        setLayout(new BorderLayout());
        setOpaque(false);
        setBorder(new EmptyBorder(0, 0, 0, 0));

        // Container Panel with shadow and rounded corners
        JPanel tableContainer = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                g2.dispose();
            }
        };
        tableContainer.setBackground(PANEL_COLOR);
        tableContainer.setBorder(new EmptyBorder(5, 5, 5, 5));

        // Custom JTable
        JTable table = new JTable(new DefaultTableModel(data, columns));
        table.setRowHeight(45);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(BORDER_COLOR);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(Color.decode("#EFF6FF"));
        table.setSelectionForeground(Color.BLACK);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        // Custom Renderer for padding and centering
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (c instanceof JLabel) {
                    ((JLabel) c).setBorder(new EmptyBorder(0, 20, 0, 20));
                    ((JLabel) c).setVerticalAlignment(SwingConstants.CENTER);
                }
                if (!isSelected) {
                    c.setBackground(Color.WHITE);
                }
                return c;
            }
        };
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }

        // Custom Header
        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(0, 45));
        header.setBackground(HEADER_BG);
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setForeground(TEXT_DARK);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));

        // ScrollPane
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(Color.WHITE);
        tableContainer.add(scrollPane, BorderLayout.CENTER);

        add(tableContainer, BorderLayout.CENTER);
    }

    public static void main(String[] args) {
        JFrame frame = new JFrame("Test Modern Table");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(900, 600);
        frame.setLocationRelativeTo(null);
        frame.getContentPane().setBackground(Color.decode("#F3F4F6"));
        frame.setLayout(new BorderLayout());
        JPanel mainWrapper = new JPanel(new BorderLayout());
        mainWrapper.setBorder(new EmptyBorder(30,30,30,30));
        mainWrapper.setBackground(Color.decode("#F3F4F6"));
        frame.add(mainWrapper);

        String[] cols = {"ID", "Người dùng", "Email", "Trạng thái", "Hành động"};
        Object[][] data = {
            {"#USR-001", "Alice Nguyen", "alice@example.com", "Online", "..." },
            {"#USR-002", "Bob Smith", "bob@example.com", "Offline", "..." },
            {"#USR-003", "Charlie", "charlie@example.com", "Online", "..." }
        };

        FlatMacLightLaf.setup();
        mainWrapper.add(new ModernTableView(cols, data), BorderLayout.CENTER);
        frame.setVisible(true);
    }
}
