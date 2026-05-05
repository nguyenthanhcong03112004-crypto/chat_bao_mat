package core;

import java.security.PrivateKey;

import javax.crypto.spec.SecretKeySpec;

public class SessionManager {
    private static String currentUserEmail;
    private static int currentUserId;
    private static String currentUserName;
    private static PrivateKey currentUserPrivateKey;
    private static SecretKeySpec fileTransferKey; // Khóa AES động cho việc truyền file

    public static void setSession(int id, String email, String name, PrivateKey privateKey) {
        currentUserId = id;
        currentUserEmail = email;
        currentUserName = name;
        currentUserPrivateKey = privateKey;
    }

    public static int getCurrentUserId() {
        return currentUserId;
    }

    public static void setFileTransferKey(SecretKeySpec key) {
        fileTransferKey = key;
    }

    public static SecretKeySpec getFileTransferKey() {
        return fileTransferKey;
    }

    public static String getCurrentUserEmail() {
        return currentUserEmail;
    }

    public static String getCurrentUserName() {
        return currentUserName;
    }

    public static PrivateKey getCurrentUserPrivateKey() {
        return currentUserPrivateKey;
    }

    public static void clearSession() {
        currentUserEmail = null;
        currentUserPrivateKey = null;
        fileTransferKey = null;
    }
}