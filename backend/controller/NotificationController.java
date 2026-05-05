package backend.controller;

import backend.model.Notification;
import backend.repository.NotificationRepository;
import java.util.List;

public class NotificationController {
    private NotificationRepository repository;

    public NotificationController() {
        this.repository = new NotificationRepository();
    }

    public boolean createNotification(int userId, String type, String content) {
        return repository.addNotification(new Notification(userId, type, content));
    }

    public List<Notification> getNotifications(int userId) {
        return repository.getByUserId(userId);
    }

    public boolean markAllAsRead(int userId) {
        return repository.markAsRead(userId);
    }

    public int getUnreadCount(int userId) {
        return repository.getUnreadCount(userId);
    }
}
