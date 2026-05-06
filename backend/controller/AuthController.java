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
                backend.util.Logger.info("AuthController: \u0110ang t\u1ea1o t\u00e0i kho\u1ea3n m\u1edbi cho Google User: " + email);
                // T\u1ef1 \u0111\u1ed9ng \u0111\u0103ng k\u00fd m\u1edbi
                user = new User();
                user.setEmail(email);
                user.setUsername(name != null ? name : email.split("@")[0]);
                user.setGoogleId(googleId);
                user.setAvatarUrl(avatar);
                user.setBio("Ng\u01b0\u1eddi d\u00f9ng \u0111\u00e3 k\u1ebft n\u1ed1i qua Google.");
                user.setRole("client");
                user.setStatus("online");
                user.setPasswordHash(""); // No password for Google users
                
                backend.util.Logger.info("AuthController: Khởi tạo Profile mới [Name: " + user.getUsername() + ", Avatar: " + (avatar != null ? "Có" : "Không") + "]");
                
                if (!userRepository.save(user)) return null;
                user = userRepository.findByEmail(email); // Get with ID
            } else {
                backend.util.Logger.info("AuthController: \u0110\u0103ng nh\u1eadp Google User hi\u1ec7n t\u1ea1i: " + email);
                // C\u1eadp nh\u1eadt th\u00f4ng tin Google n\u1ebfu \u0111\u00e3 t\u1ed3n t\u1ea1i
                user.setGoogleId(googleId);
                if (name != null) user.setUsername(name);
                if (avatar != null) user.setAvatarUrl(avatar);
                user.setStatus("online");
                
                backend.util.Logger.info("AuthController: Cập nhật Profile hiện tại [Name: " + user.getUsername() + ", Avatar: " + (avatar != null ? "Có" : "Không") + "]");
                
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
