package admin.management;

import backend.util.Logger;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

public class LogViewerPanel extends JPanel {
    private JTextArea logArea;
    private Timer refreshTimer;

    public LogViewerPanel() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(new EmptyBorder(20, 20, 20, 20));

        // Top Toolbar
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        
        JLabel title = new JLabel("Hệ thống Logs (Real-time)");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        toolbar.add(title, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setOpaque(false);
        
        JButton clearBtn = new JButton("Xóa trắng");
        clearBtn.putClientProperty("JComponent.roundRect", true);
        clearBtn.addActionListener(e -> logArea.setText(""));
        
        JButton refreshBtn = new JButton("Làm mới");
        refreshBtn.putClientProperty("JComponent.roundRect", true);
        refreshBtn.addActionListener(e -> updateLogs());
        
        actions.add(clearBtn);
        actions.add(refreshBtn);
        toolbar.add(actions, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);

        // Log Area
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        logArea.setBackground(Color.decode("#F8FAFC"));
        logArea.setForeground(Color.decode("#1E293B"));
        
        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setBorder(BorderFactory.createLineBorder(Color.decode("#E2E8F0")));
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        // Auto-refresh timer (every 2 seconds)
        refreshTimer = new Timer(2000, e -> updateLogs());
        refreshTimer.start();
        
        updateLogs();
    }

    private void updateLogs() {
        List<String> logs = Logger.getRecentLogs();
        StringBuilder sb = new StringBuilder();
        for (String log : logs) {
            sb.append(log).append("\n");
        }
        
        // Preserve scroll position if at bottom
        JScrollBar vertical = ((JScrollPane)logArea.getParent().getParent()).getVerticalScrollBar();
        boolean isAtBottom = vertical.getValue() + vertical.getVisibleAmount() >= vertical.getMaximum();
        
        logArea.setText(sb.toString());
        
        if (isAtBottom) {
            SwingUtilities.invokeLater(() -> vertical.setValue(vertical.getMaximum()));
        }
    }
}
