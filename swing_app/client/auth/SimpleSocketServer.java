package client.auth;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;

public class SimpleSocketServer {
    public static void main(String[] args) {
        int port = 12345; // Khớp với port trong hàm sendRegistrationDataToServer của RegisterView
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("=== SOCKET SERVER KHỞI ĐỘNG ===");
            System.out.println("Đang lắng nghe kết nối tại port " + port + "...");

            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("\n[+] Client mới đã kết nối: " + clientSocket.getInetAddress().getHostAddress());

                // Sử dụng luồng riêng để không chặn luồng chính của Server
                new Thread(() -> {
                    try (BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()))) {
                        String inputLine;
                        while ((inputLine = in.readLine()) != null) {
                            String type = getJsonValue(inputLine, "type");
                            String content = getJsonValue(inputLine, "content");

                            if (!type.isEmpty()) {
                                System.out.println("[+] Nhận gói tin phân loại: " + type);
                                System.out.println("    - Nội dung: "
                                        + (content.length() > 60 ? content.substring(0, 60) + "..." : content));
                            } else {
                                System.out.println("[DỮ LIỆU NHẬN ĐƯỢC]: " + inputLine);
                            }
                        }
                    } catch (Exception e) {
                        System.err.println("Lỗi khi đọc dữ liệu từ Client: " + e.getMessage());
                    }
                }).start();
            }
        } catch (Exception e) {
            System.err.println("Lỗi khởi tạo Server: " + e.getMessage());
        }
    }

    private static String getJsonValue(String json, String key) {
        String search1 = "\"" + key + "\":\"";
        String search2 = "\"" + key + "\": \"";
        int start = json.indexOf(search1);
        if (start == -1) {
            start = json.indexOf(search2);
            if (start != -1)
                start += search2.length();
        } else {
            start += search1.length();
        }
        if (start == -1)
            return "";
        int end = json.indexOf("\"", start);
        if (end == -1)
            return "";
        return json.substring(start, end);
    }
}