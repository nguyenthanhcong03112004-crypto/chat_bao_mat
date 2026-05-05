package backend.util;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class Logger {
    private static final String LOG_FILE = "app_logs.txt";
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final List<String> memoryLogs = new ArrayList<>();

    public static void info(String message) {
        log("INFO", message);
    }

    public static void error(String message, Exception e) {
        log("ERROR", message + (e != null ? " - " + e.getMessage() : ""));
    }

    public static void debug(String message) {
        log("DEBUG", message);
    }

    private static void log(String level, String message) {
        String timestamp = LocalDateTime.now().format(formatter);
        String logEntry = String.format("[%s] [%s] %s", timestamp, level, message);
        
        // Print to console
        System.out.println(logEntry);
        
        // Save to memory (for UI)
        synchronized (memoryLogs) {
            memoryLogs.add(logEntry);
            if (memoryLogs.size() > 1000) memoryLogs.remove(0);
        }
        
        // Save to file
        try (PrintWriter out = new PrintWriter(new FileWriter(LOG_FILE, true))) {
            out.println(logEntry);
        } catch (IOException e) {
            System.err.println("Could not write to log file: " + e.getMessage());
        }
    }

    public static void dbLog(int userId, String action, String details) {
        info("DB_LOG: " + action + " - " + details);
        backend.repository.AuditLogRepository.log(userId, action, details, "127.0.0.1");
    }

    public static List<String> getRecentLogs() {
        synchronized (memoryLogs) {
            return new ArrayList<>(memoryLogs);
        }
    }
}
