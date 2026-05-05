package backend.controller;

import backend.model.User;
import backend.repository.UserRepository;
import java.sql.SQLException;
import java.util.List;

public class UserController {
    private UserRepository userRepository;

    public UserController() {
        this.userRepository = new UserRepository();
    }

    public List<User> getAllUsers() {
        try {
            return userRepository.findAll();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    public boolean createUser(User user) {
        try {
            return userRepository.save(user);
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean updateUser(User user) {
        try {
            return userRepository.update(user);
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean deleteUser(int id) {
        try {
            return userRepository.delete(id);
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean banUser(int id) {
        try {
            return userRepository.updateStatus(id, "banned");
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
