package backend.server;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import backend.model.Message;
import backend.model.User;
import backend.controller.AuthController;
import backend.repository.MessageRepository;
import backend.repository.UserRepository;
import backend.repository.GroupRepository;
import java.sql.SQLException;
import java.util.List;

public class ServerProtocol {
    private static final Gson gson = new Gson();
    private static final MessageRepository msgRepo = new MessageRepository();
    private static final UserRepository userRepo = new UserRepository();
    private static final GroupRepository groupRepo = new GroupRepository();
    private static final AuthController authController = new AuthController();
    private static final backend.controller.NotificationController notifController = new backend.controller.NotificationController();
    private static final backend.controller.FriendController friendController = new backend.controller.FriendController();
    private static final backend.controller.GroupController groupController = new backend.controller.GroupController();

    public static void process(String rawMsg, ClientHandler sender) {
        System.out.println("DEBUG SERVER: Nhận rawMsg [" + rawMsg + "]");
        try {
            JsonObject json = gson.fromJson(rawMsg, JsonObject.class);
            String type = json.get("type").getAsString();
            System.out.println("DEBUG SERVER: Type [" + type + "]");

            switch (type) {
                case "AUTH":
                    handleAuth(json, sender);
                    break;
                case "REGISTER":
                    handleRegister(json, sender);
                    break;
                case "CHAT":
                    handleChat(json, sender);
                    break;
                case "GET_MESSAGES":
                    handleGetMessages(json, sender);
                    break;
                case "GET_PUBLIC_KEY":
                    handleGetPublicKey(json, sender);
                    break;
                case "GET_ALL_USERS":
                    handleGetAllUsers(json, sender);
                    break;
                case "SEEN":
                case "TYPING":
                    handleTyping(json, sender);
                    break;
                case "PING":
                    sender.sendRaw("{\"type\":\"PONG\"}");
                    break;
                case "CREATE_GROUP":
                    handleCreateGroup(json, sender);
                    break;
                case "GET_MY_GROUPS":
                    handleGetMyGroups(json, sender);
                    break;
                case "POST_REACTION":
                    // Like/Unlike logic is handled via PostController directly for now, 
                    // but we can broadcast it here if we want real-time updates.
                    break;
                case "POST_COMMENT":
                    // Comment logic is handled via PostController directly for now.
                    break;
                case "TAG_NOTIFICATION":
                    handleTagNotification(json, sender);
                    break;
                case "GET_NOTIFICATIONS":
                    handleGetNotifications(json, sender);
                    break;
                case "MARK_NOTIFICATIONS_READ":
                    handleMarkNotificationsRead(json, sender);
                    break;
                case "SEND_SYSTEM_NOTIFICATION":
                    handleSendSystemNotification(json, sender);
                    break;
                case "ADD_FRIEND_BY_ID":
                    handleAddFriendById(json, sender);
                    break;
                case "JOIN_GROUP":
                    handleJoinGroup(json, sender);
                    break;
                case "UNSEND_MESSAGE":
                    handleUnsendMessage(json, sender);
                    break;
                case "PIN_MESSAGE":
                    handlePinMessage(json, sender);
                    break;
                default:
                    sender.sendRaw("{\"type\":\"ERROR\", \"message\":\"Unknown message type\"}");
            }
        } catch (Exception e) {
            sender.sendRaw("{\"type\":\"ERROR\", \"message\":\"Invalid JSON format\"}");
            e.printStackTrace();
        }
    }

    private static void handleAuth(JsonObject json, ClientHandler sender) {
        int userId = json.get("userId").getAsInt();
        sender.setUserId(userId);
        ChatServer.addClient(userId, sender);
        backend.util.Logger.info("User authenticated on socket: " + userId);
        sender.sendRaw("{\"type\":\"AUTH_SUCCESS\"}");
    }

    private static void handleRegister(JsonObject json, ClientHandler sender) {
        User user = new User();
        user.setEmail(json.get("email").getAsString());
        user.setPasswordHash(json.get("passwordHash").getAsString());
        user.setUsername(json.get("userName").getAsString());
        user.setPublicKey(json.get("publicKey").getAsString());
        user.setEncryptedPrivateKey(json.get("encryptedPrivateKey").getAsString());
        user.setRole("client");
        user.setStatus("offline");

        if (authController.register(user)) {
            sender.sendRaw("{\"type\":\"REGISTER_SUCCESS\"}");
        } else {
            sender.sendRaw("{\"type\":\"REGISTER_FAIL\", \"message\":\"Email already exists\"}");
        }
    }

    private static void handleGetMessages(JsonObject json, ClientHandler sender) {
        try {
            List<backend.model.Message> messages;
            if (json.has("targetUserId")) {
                int targetId = json.get("targetUserId").getAsInt();
                messages = msgRepo.findByConversation(sender.getUserId(), targetId);
            } else if (json.has("groupId")) {
                int groupId = json.get("groupId").getAsInt();
                messages = msgRepo.findByGroup(sender.getUserId(), groupId);
            } else {
                sender.sendRaw("{\"type\":\"ERROR\", \"message\":\"Missing targetUserId or groupId\"}");
                return;
            }

            JsonObject response = new JsonObject();
            response.addProperty("type", "MESSAGES_HISTORY");
            response.add("messages", gson.toJsonTree(messages));
            sender.sendRaw(gson.toJson(response));
        } catch (SQLException e) {
            backend.util.Logger.error("Database error in handleGetMessages", e);
        }
    }

    private static void handleChat(JsonObject json, ClientHandler sender) {
        try {
            Message msg = gson.fromJson(json.get("data"), Message.class);
            
            // Logic cho AI Assistant (SecureBot ID: 0)
            if (msg.getReceiverId() != null && msg.getReceiverId() == 0) {
                backend.util.Logger.info("ServerProtocol: Tin nhắn gửi đến SecureBot từ User " + msg.getSenderId());
                
                // 1. Lưu tin nhắn của người dùng vào DB trước
                msgRepo.save(msg);

                new Thread(() -> {
                    try {
                        // 2. Lấy phản hồi từ AI
                        String content = msg.getContent();
                        if (content.startsWith("RSA_ENC[")) {
                            content = content.substring(8, content.length() - 1);
                            try {
                                content = new String(java.util.Base64.getDecoder().decode(content), java.nio.charset.StandardCharsets.UTF_8);
                            } catch (Exception e) {}
                        } else if (content.startsWith("GROUP_ENC[")) {
                            content = content.substring(10, content.length() - 1);
                            try {
                                content = new String(java.util.Base64.getDecoder().decode(content), java.nio.charset.StandardCharsets.UTF_8);
                            } catch (Exception e) {}
                        }

                        String aiResponse = backend.util.AIChatService.getAIResponse(content);
                        
                        // 3. Tạo đối tượng tin nhắn của AI và lưu vào DB
                        Message aiMsg = new Message();
                        aiMsg.setSenderId(0); // ID của AI là 0
                        aiMsg.setReceiverId(msg.getSenderId());
                        aiMsg.setContent(aiResponse);
                        aiMsg.setContentType("text");
                        
                        msgRepo.save(aiMsg);

                        // 4. Gửi phản hồi về cho người dùng qua Socket
                        sender.sendRaw(createResponse("CHAT_RECEIVE", aiMsg));
                        
                    } catch (Exception e) {
                        backend.util.Logger.error("Lỗi xử lý AI", e);
                        sender.sendRaw("{\"type\":\"ERROR\", \"message\":\"AI Error: " + e.getMessage() + "\"}");
                    }
                }).start();
                return; 
            }

            msgRepo.save(msg);

            // Relay to recipient
            if (msg.getReceiverId() != null) {
                ClientHandler receiver = ChatServer.getClient(msg.getReceiverId());
                if (receiver != null) {
                    receiver.sendRaw(createResponse("CHAT_RECEIVE", msg));
                }
            } else if (msg.getGroupId() != null) {
                List<Integer> memberIds = groupRepo.getGroupMembers(msg.getGroupId());
                for (int mid : memberIds) {
                    if (mid != msg.getSenderId()) {
                        ClientHandler receiver = ChatServer.getClient(mid);
                        if (receiver != null) {
                            receiver.sendRaw(createResponse("CHAT_RECEIVE", msg));
                        }
                    }
                }
            }
        } catch (SQLException e) {
            backend.util.Logger.error("Database error in handleChat", e);
        }
    }

    private static void handleGetPublicKey(JsonObject json, ClientHandler sender) {
        try {
            // Support both targetUserId (int) and email (String)
            String publicKey = null;
            if (json.has("targetUserId")) {
                int targetId = json.get("targetUserId").getAsInt();
                publicKey = userRepo.getPublicKey(targetId);
            } else if (json.has("email")) {
                String email = json.get("email").getAsString();
                User user = userRepo.findByEmail(email);
                if (user != null) publicKey = user.getPublicKey();
            }

            JsonObject response = new JsonObject();
            response.addProperty("type", "PUBLIC_KEY");
            if (json.has("email")) {
                response.addProperty("email", json.get("email").getAsString());
            } else if (json.has("targetUserId")) {
                response.addProperty("targetUserId", json.get("targetUserId").getAsInt());
            }
            response.addProperty("publicKey", publicKey != null ? publicKey : "");
            sender.sendRaw(gson.toJson(response));
        } catch (SQLException e) {
            backend.util.Logger.error("Database error in handleGetPublicKey", e);
        }
    }

    private static void handleGetAllUsers(JsonObject json, ClientHandler sender) {
        try {
            List<User> users = userRepo.findAll();
            JsonObject response = new JsonObject();
            response.addProperty("type", "ALL_USERS_RESPONSE");
            response.add("users", gson.toJsonTree(users));
            sender.sendRaw(gson.toJson(response));
        } catch (SQLException e) {
            backend.util.Logger.error("Database error in handleGetAllUsers", e);
        }
    }

    private static void handleCreateGroup(JsonObject json, ClientHandler sender) {
        try {
            backend.util.Logger.info("Server: Bắt đầu tạo nhóm từ user " + sender.getUserId());
            JsonObject content = gson.fromJson(json.get("content").getAsString(), JsonObject.class);
            String groupName = content.get("group_name").getAsString();
            com.google.gson.JsonArray membersArray = content.getAsJsonArray("members");

            backend.model.Group group = new backend.model.Group();
            group.setName(groupName);
            group.setCreatorId(sender.getUserId());

            if (groupRepo.save(group)) {
                backend.util.Logger.info("Server: Đã lưu nhóm vào DB, ID=" + group.getId());
                // Thêm người tạo vào nhóm
                groupRepo.addMember(group.getId(), sender.getUserId());

                // Thêm các thành viên khác theo email
                for (com.google.gson.JsonElement el : membersArray) {
                    String email = el.getAsString();
                    User u = userRepo.findByEmail(email);
                    if (u != null) {
                        groupRepo.addMember(group.getId(), u.getId());
                        backend.util.Logger.info("Server: Đã thêm thành viên " + email + " vào nhóm");
                    }
                }

                // Thông báo cho tất cả thành viên trong nhóm (nếu đang online)
                List<Integer> memberIds = groupRepo.getGroupMembers(group.getId());
                JsonObject response = new JsonObject();
                response.addProperty("type", "GROUP_CREATED");
                response.addProperty("groupId", group.getId());
                response.addProperty("name", group.getName());
                
                com.google.gson.JsonArray memberEmails = new com.google.gson.JsonArray();
                for (int mid : memberIds) {
                    User u = userRepo.findById(mid);
                    if (u != null) memberEmails.add(u.getEmail());
                }
                response.add("members", memberEmails);

                String resStr = gson.toJson(response);
                int count = 0;
                for (int mid : memberIds) {
                    ClientHandler h = ChatServer.getClient(mid);
                    if (h != null) {
                        h.sendRaw(resStr);
                        count++;
                    }
                }
                backend.util.Logger.info("Server: Đã thông báo GROUP_CREATED cho " + count + " thành viên online");
            } else {
                sender.sendRaw("{\"type\":\"ERROR\", \"message\":\"Failed to save group to database\"}");
            }
        } catch (Exception e) {
            backend.util.Logger.error("Error in handleCreateGroup", e);
            sender.sendRaw("{\"type\":\"ERROR\", \"message\":\"Server error during group creation: " + e.getMessage() + "\"}");
        }
    }

    private static void handleGetMyGroups(JsonObject json, ClientHandler sender) {
        try {
            List<backend.model.Group> groups = groupRepo.findByUser(sender.getUserId());
            JsonObject response = new JsonObject();
            response.addProperty("type", "MY_GROUPS_RESPONSE");
            response.add("groups", gson.toJsonTree(groups));
            sender.sendRaw(gson.toJson(response));
        } catch (SQLException e) {
            backend.util.Logger.error("Database error in handleGetMyGroups", e);
        }
    }

    private static String createResponse(String type, Object data) {
        JsonObject json = new JsonObject();
        json.addProperty("type", type);
        json.add("data", gson.toJsonTree(data));
        return gson.toJson(json);
    }

    private static void handleTagNotification(JsonObject json, ClientHandler sender) {
        try {
            String targetUser = json.get("targetUser").getAsString();
            String message = json.get("message").getAsString();
            
            User u = userRepo.findByUsername(targetUser);
            if (u != null) {
                // Persist notification
                notifController.createNotification(u.getId(), "TAG", message);
                
                ClientHandler targetHandler = ChatServer.getClient(u.getId());
                if (targetHandler != null) {
                    JsonObject notif = new JsonObject();
                    notif.addProperty("type", "PUSH_NOTIFICATION");
                    notif.addProperty("message", message);
                    targetHandler.sendRaw(gson.toJson(notif));
                }
            }
        } catch (Exception e) {
            backend.util.Logger.error("Error in handleTagNotification", e);
        }
    }

    private static void handleGetNotifications(JsonObject json, ClientHandler sender) {
        List<backend.model.Notification> notifications = notifController.getNotifications(sender.getUserId());
        JsonObject response = new JsonObject();
        response.addProperty("type", "NOTIFICATIONS_RESPONSE");
        response.add("notifications", gson.toJsonTree(notifications));
        sender.sendRaw(gson.toJson(response));
    }

    private static void handleMarkNotificationsRead(JsonObject json, ClientHandler sender) {
        notifController.markAllAsRead(sender.getUserId());
        sender.sendRaw("{\"type\":\"MARK_READ_SUCCESS\"}");
    }

    private static void handleSendSystemNotification(JsonObject json, ClientHandler sender) {
        // Only admins should do this (simplified check)
        try {
            User senderUser = userRepo.findById(sender.getUserId());
            if (senderUser != null && ("admin".equalsIgnoreCase(senderUser.getRole()) || "Super Admin".equalsIgnoreCase(senderUser.getRole()))) {
                String message = json.get("message").getAsString();
                List<User> allUsers = userRepo.findAll();
                for (User u : allUsers) {
                    notifController.createNotification(u.getId(), "SYSTEM", message);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void handleTyping(JsonObject json, ClientHandler sender) {
        try {
            int senderId = sender.getUserId();
            String typingUser = json.has("senderName") ? json.get("senderName").getAsString() : "Ai đó";
            
            if (json.has("receiverId")) {
                int receiverId = json.get("receiverId").getAsInt();
                ClientHandler receiver = ChatServer.getClient(receiverId);
                if (receiver != null) {
                    JsonObject relay = new JsonObject();
                    relay.addProperty("type", "TYPING");
                    relay.addProperty("content", typingUser);
                    receiver.sendRaw(gson.toJson(relay));
                }
            } else if (json.has("groupId")) {
                int groupId = json.get("groupId").getAsInt();
                List<Integer> memberIds = groupRepo.getGroupMembers(groupId);
                for (int mid : memberIds) {
                    if (mid != senderId) {
                        ClientHandler receiver = ChatServer.getClient(mid);
                        if (receiver != null) {
                            JsonObject relay = new JsonObject();
                            relay.addProperty("type", "TYPING");
                            relay.addProperty("content", typingUser);
                            receiver.sendRaw(gson.toJson(relay));
                        }
                    }
                }
            }
        } catch (Exception e) {
            backend.util.Logger.error("Error in handleTyping", e);
        }
    }

    private static void handleAddFriendById(JsonObject json, ClientHandler sender) {
        try {
            int friendId = json.get("friendId").getAsInt();
            boolean success = friendController.sendFriendRequest(sender.getUserId(), friendId);
            JsonObject response = new JsonObject();
            response.addProperty("type", "ADD_FRIEND_RESPONSE");
            response.addProperty("success", success);
            response.addProperty("message", success ? "Đã gửi lời mời kết bạn!" : "Lỗi: Không thể gửi lời mời.");
            sender.sendRaw(gson.toJson(response));
        } catch (Exception e) {
            backend.util.Logger.error("Error in handleAddFriendById", e);
        }
    }

    private static void handleJoinGroup(JsonObject json, ClientHandler sender) {
        try {
            int groupId = json.get("groupId").getAsInt();
            boolean success = groupController.joinGroup(groupId, sender.getUserId());
            JsonObject response = new JsonObject();
            response.addProperty("type", "JOIN_GROUP_RESPONSE");
            response.addProperty("success", success);
            response.addProperty("message", success ? "Đã gia nhập nhóm!" : "Lỗi: Không thể gia nhập nhóm.");
            sender.sendRaw(gson.toJson(response));
        } catch (Exception e) {
            backend.util.Logger.error("Error in handleJoinGroup", e);
        }
    }

    private static void handleUnsendMessage(JsonObject json, ClientHandler sender) {
        try {
            int messageId = json.get("messageId").getAsInt();
            if (msgRepo.unsendMessage(messageId)) {
                // Broadcast to relevant users
                JsonObject response = new JsonObject();
                response.addProperty("type", "MESSAGE_UNSENT");
                response.addProperty("messageId", messageId);
                
                String resStr = gson.toJson(response);
                sender.sendRaw(resStr); // Send back to sender
                
                if (json.has("receiverId")) {
                    int receiverId = json.get("receiverId").getAsInt();
                    ClientHandler receiver = ChatServer.getClient(receiverId);
                    if (receiver != null) receiver.sendRaw(resStr);
                } else if (json.has("groupId")) {
                    int groupId = json.get("groupId").getAsInt();
                    List<Integer> memberIds = groupRepo.getGroupMembers(groupId);
                    for (int mid : memberIds) {
                        if (mid != sender.getUserId()) {
                            ClientHandler receiver = ChatServer.getClient(mid);
                            if (receiver != null) receiver.sendRaw(resStr);
                        }
                    }
                }
            }
        } catch (Exception e) {
            backend.util.Logger.error("Error in handleUnsendMessage", e);
        }
    }

    private static void handlePinMessage(JsonObject json, ClientHandler sender) {
        try {
            int messageId = json.get("messageId").getAsInt();
            boolean isPinned = json.get("isPinned").getAsBoolean();
            if (msgRepo.pinMessage(messageId, isPinned)) {
                JsonObject response = new JsonObject();
                response.addProperty("type", "MESSAGE_PINNED");
                response.addProperty("messageId", messageId);
                response.addProperty("isPinned", isPinned);
                
                String resStr = gson.toJson(response);
                sender.sendRaw(resStr); // Send back to sender
                
                if (json.has("receiverId")) {
                    int receiverId = json.get("receiverId").getAsInt();
                    ClientHandler receiver = ChatServer.getClient(receiverId);
                    if (receiver != null) receiver.sendRaw(resStr);
                } else if (json.has("groupId")) {
                    int groupId = json.get("groupId").getAsInt();
                    List<Integer> memberIds = groupRepo.getGroupMembers(groupId);
                    for (int mid : memberIds) {
                        if (mid != sender.getUserId()) {
                            ClientHandler receiver = ChatServer.getClient(mid);
                            if (receiver != null) receiver.sendRaw(resStr);
                        }
                    }
                }
            }
        } catch (Exception e) {
            backend.util.Logger.error("Error in handlePinMessage", e);
        }
    }
}
