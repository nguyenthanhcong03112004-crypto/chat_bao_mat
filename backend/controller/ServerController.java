package backend.controller;

import backend.server.ChatServer;
import java.util.Map;
import java.util.Set;

public class ServerController {

    public void startServer() {
        new Thread(() -> ChatServer.main(new String[]{})).start();
    }

    public void stopServer() {
        // Implementation for graceful shutdown (simplified)
        System.out.println("Stopping server...");
    }

    public Map<Integer, String> getActiveSessions() {
        Map<Integer, String> sessions = new java.util.HashMap<>();
        ChatServer.getAllClients().forEach((id, handler) -> {
            sessions.put(id, handler.getSocket().getInetAddress().getHostAddress());
        });
        return sessions;
    }

    public void kickUser(int userId) {
        if (ChatServer.getClient(userId) != null) {
            ChatServer.getClient(userId).sendRaw("{\"type\":\"KICKED\"}");
            ChatServer.removeClient(userId);
        }
    }
}
