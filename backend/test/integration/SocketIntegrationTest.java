package backend.test.integration;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import backend.server.ChatServer;
import backend.model.Message;

import java.io.*;
import java.net.Socket;

public class SocketIntegrationTest {
    public static void main(String[] args) {
        // 1. Start Server in separate thread
        new Thread(() -> ChatServer.main(new String[]{})).start();

        try {
            Thread.sleep(1000); // Wait for server to start

            System.out.println("--- Testing Socket Integration ---");

            // 2. Client 1 Connection (User ID 1)
            Socket s1 = new Socket("localhost", 12345);
            PrintWriter out1 = new PrintWriter(s1.getOutputStream(), true);
            BufferedReader in1 = new BufferedReader(new InputStreamReader(s1.getInputStream()));

            out1.println("{\"type\":\"AUTH\", \"userId\":1}");
            System.out.println("Client 1 Auth: " + in1.readLine());

            // 3. Client 2 Connection (User ID 2)
            Socket s2 = new Socket("localhost", 12345);
            PrintWriter out2 = new PrintWriter(s2.getOutputStream(), true);
            BufferedReader in2 = new BufferedReader(new InputStreamReader(s2.getInputStream()));

            out2.println("{\"type\":\"AUTH\", \"userId\":2}");
            System.out.println("Client 2 Auth: " + in2.readLine());

            // 4. Client 1 sends message to Client 2
            Message msg = new Message();
            msg.setSenderId(1);
            msg.setReceiverId(2);
            msg.setContent("Hello from Client 1!");
            msg.setContentType("text");

            JsonObject chatMsg = new JsonObject();
            chatMsg.addProperty("type", "CHAT");
            chatMsg.add("data", new Gson().toJsonTree(msg));

            out1.println(new Gson().toJson(chatMsg));
            System.out.println("Client 1 sent message");

            // 5. Client 2 receives message
            String received = in2.readLine();
            System.out.println("Client 2 received: " + received);

            if (received != null && received.contains("Hello from Client 1!")) {
                System.out.println("[PASS] Socket integration test successful");
            } else {
                System.out.println("[FAIL] Socket integration test failed");
            }

            s1.close();
            s2.close();
            
            System.out.println("--- Socket Tests Completed ---");
            System.exit(0);

        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }
}
