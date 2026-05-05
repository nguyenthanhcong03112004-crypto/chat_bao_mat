package backend.controller;

import backend.repository.FriendRepository;
import java.util.List;
import java.util.Map;

public class FriendController {
    private final FriendRepository friendRepository;

    public FriendController() {
        this.friendRepository = new FriendRepository();
    }

    public String getFriendStatus(int userId1, int userId2) {
        return friendRepository.getFriendStatus(userId1, userId2);
    }

    public boolean sendFriendRequest(int fromUserId, int toUserId) {
        return friendRepository.sendFriendRequest(fromUserId, toUserId);
    }

    public boolean acceptFriendRequest(int userId, int requesterId) {
        return friendRepository.updateFriendStatus(userId, requesterId, "accepted", userId);
    }

    public boolean rejectFriendRequest(int userId, int requesterId) {
        return friendRepository.updateFriendStatus(userId, requesterId, "rejected", userId);
    }
    
    public boolean unfriend(int userId, int friendId) {
        return friendRepository.updateFriendStatus(userId, friendId, "none", userId); // Or delete
    }

    public List<Map<String, Object>> getFriendsList(int userId) {
        return friendRepository.getFriendsList(userId);
    }
    
    public List<Map<String, Object>> getPendingRequests(int userId) {
        return friendRepository.getPendingRequests(userId);
    }

    public int getFriendCount(int userId) {
        return friendRepository.getFriendCount(userId);
    }

    public List<Map<String, Object>> getSuggestedFriends(int userId) {
        return friendRepository.getSuggestedFriends(userId);
    }
}
