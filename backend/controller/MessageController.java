package backend.controller;

import backend.model.Message;
import backend.repository.MessageRepository;
import java.sql.SQLException;
import java.util.List;

public class MessageController {
    private MessageRepository messageRepository;

    public MessageController() {
        this.messageRepository = new MessageRepository();
    }

    public List<Message> getChatHistory(int user1, int user2) {
        try {
            return messageRepository.findByConversation(user1, user2);
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<Message> getGroupHistory(int groupId) {
        try {
            return messageRepository.findByGroup(0, groupId); // 0 or current user ID if available in context
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    public boolean saveMessage(Message msg) {
        try {
            return messageRepository.save(msg);
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean markAsSeen(int messageId) {
        try {
            return messageRepository.markAsSeen(messageId);
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean deleteMessage(int messageId) {
        try {
            return messageRepository.delete(messageId);
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
