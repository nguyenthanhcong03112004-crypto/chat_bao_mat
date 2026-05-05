package backend.controller;

import backend.model.User;
import backend.repository.UserRepository;
import java.sql.SQLException;

public class AuthController {
    private UserRepository userRepository;

    public AuthController() {
        this.userRepository = new UserRepository();
    }

    public User login(String email, String passwordHash) {
        try {
            User user = userRepository.findByEmail(email);
            if (user != null && user.getPasswordHash().equals(passwordHash)) {
                if ("banned".equals(user.getStatus())) {
                    return null;
                }
                userRepository.updateStatus(user.getId(), "online");
                return user;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public User loginWithGoogle(String googleId, String email, String name, String avatar) {
        try {
            User user = userRepository.findByEmail(email);
            if (user == null) {
                backend.util.Logger.info("AuthController: Đang tạo tài khoản mới cho Google User: " + email);
                // Tự động đăng ký mới
                user = new User();
                user.setEmail(email);
                user.setUsername(name != null ? name : email.split("@")[0]);
                user.setGoogleId(googleId);
                user.setAvatarUrl(avatar);
                user.setRole("client");
                user.setStatus("online");
                user.setPasswordHash(""); // No password for Google users
                if (!userRepository.save(user)) return null;
                user = userRepository.findByEmail(email); // Get with ID
            } else {
                backend.util.Logger.info("AuthController: Đăng nhập Google User hiện tại: " + email);
                // Cập nhật thông tin Google nếu đã tồn tại
                user.setGoogleId(googleId);
                user.setStatus("online");
                userRepository.update(user);
            }
            userRepository.updateStatus(user.getId(), "online");
            return user;
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    public boolean register(User user) {
        try {
            if (userRepository.findByEmail(user.getEmail()) != null) {
                return false; // Email already exists
            }
            return userRepository.save(user);
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public void logout(int userId) {
        try {
            userRepository.updateStatus(userId, "offline");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean resetPassword(String email, String newPasswordHash) {
        try {
            User user = userRepository.findByEmail(email);
            if (user != null) {
                return userRepository.updatePassword(user.getId(), newPasswordHash);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    public java.util.List<User> searchUsers(String query) {
        try {
            return userRepository.searchUsers(query);
        } catch (SQLException e) {
            e.printStackTrace();
            return new java.util.ArrayList<>();
        }
    }

    public boolean updateProfile(User user) {
        try {
            return userRepository.update(user);
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
