package backend.test.unit;

import backend.controller.AuthController;
import backend.model.User;
import backend.db.DatabaseManager;

public class AuthControllerTest {
    public static void main(String[] args) {
        AuthController authController = new AuthController();
        
        System.out.println("--- Testing AuthController ---");

        // 1. Test Admin Login (Seed data)
        // password_hash for 'admin123' is 8c6976e5...
        String adminEmail = "admin@securechat.com";
        String adminPassHash = "8c6976e5b5410415bde908bd4dee15dfb167a9c873fc4bb8a81f6f2ab448a918";
        
        User admin = authController.login(adminEmail, adminPassHash);
        if (admin != null && "admin".equals(admin.getRole())) {
            System.out.println("[PASS] Admin login successful");
        } else {
            System.out.println("[FAIL] Admin login failed");
        }

        // 2. Test Register New User
        User newUser = new User();
        newUser.setUsername("testuser");
        newUser.setEmail("test@gmail.com");
        newUser.setPasswordHash("testpasshash");
        newUser.setRole("client");
        
        boolean registered = authController.register(newUser);
        if (registered) {
            System.out.println("[PASS] User registration successful");
        } else {
            System.out.println("[FAIL] User registration failed (maybe already exists)");
        }

        // 3. Test Login with New User
        User loggedUser = authController.login("test@gmail.com", "testpasshash");
        if (loggedUser != null && "testuser".equals(loggedUser.getUsername())) {
            System.out.println("[PASS] New user login successful");
        } else {
            System.out.println("[FAIL] New user login failed");
        }

        // Cleanup
        authController.logout(admin != null ? admin.getId() : 0);
        authController.logout(loggedUser != null ? loggedUser.getId() : 0);
        
        System.out.println("--- AuthController Tests Completed ---");
    }
}
