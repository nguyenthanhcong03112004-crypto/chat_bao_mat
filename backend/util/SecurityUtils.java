package backend.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public class SecurityUtils {

    public static String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    public static PrivateKey loadAndDecryptPrivateKey(String email, String password) throws Exception {
        String safeEmail = email.replaceAll("[^a-zA-Z0-9.-]", "_");
        String fileName = "keystore_" + safeEmail + ".json";
        String jsonContent = Files.readString(Paths.get(fileName));
        
        String encryptedPrivKeyStr = extractJsonValue(jsonContent, "encryptedPrivateKey");
        return decryptPrivateKeyWithAES(encryptedPrivKeyStr, password);
    }

    private static PrivateKey decryptPrivateKeyWithAES(String encryptedPrivateKeyBase64, String password) throws Exception {
        byte[] combined = Base64.getDecoder().decode(encryptedPrivateKeyBase64);
        byte[] iv = new byte[16];
        System.arraycopy(combined, 0, iv, 0, iv.length);
        byte[] encryptedBytes = new byte[combined.length - iv.length];
        System.arraycopy(combined, iv.length, encryptedBytes, 0, encryptedBytes.length);

        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] keyBytes = md.digest(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        SecretKeySpec secretKey = new SecretKeySpec(keyBytes, "AES");

        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, secretKey, new IvParameterSpec(iv));
        byte[] decryptedBytes = cipher.doFinal(encryptedBytes);

        PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(decryptedBytes);
        KeyFactory keyFactory = KeyFactory.getInstance("RSA");
        return keyFactory.generatePrivate(keySpec);
    }

    public static KeyPair generateKeyPair() throws NoSuchAlgorithmException {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        return kpg.generateKeyPair();
    }

    public static String encodeKey(Key key) {
        return Base64.getEncoder().encodeToString(key.getEncoded());
    }

    public static String encryptPrivateKey(PrivateKey privateKey, String password) throws Exception {
        byte[] privateKeyBytes = privateKey.getEncoded();
        
        byte[] iv = new byte[16];
        new SecureRandom().nextBytes(iv);
        
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] keyBytes = md.digest(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        SecretKeySpec secretKey = new SecretKeySpec(keyBytes, "AES");
        
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, new IvParameterSpec(iv));
        byte[] encryptedBytes = cipher.doFinal(privateKeyBytes);
        
        byte[] combined = new byte[iv.length + encryptedBytes.length];
        System.arraycopy(iv, 0, combined, 0, iv.length);
        System.arraycopy(encryptedBytes, 0, combined, iv.length, encryptedBytes.length);
        
        return Base64.getEncoder().encodeToString(combined);
    }

    public static void saveKeysToFile(String email, String publicKey, String encryptedPrivateKey) throws IOException {
        String safeEmail = email.replaceAll("[^a-zA-Z0-9.-]", "_");
        String fileName = "keystore_" + safeEmail + ".json";
        String json = String.format("{\n  \"publicKey\": \"%s\",\n  \"encryptedPrivateKey\": \"%s\"\n}", 
                                    publicKey, encryptedPrivateKey);
        Files.writeString(Paths.get(fileName), json);
    }

    private static String extractJsonValue(String json, String key) {
        String searchKey = "\"" + key + "\": \"";
        int start = json.indexOf(searchKey);
        if (start != -1) {
            start += searchKey.length();
            int end = json.indexOf("\"", start);
            if (end != -1) return json.substring(start, end);
        }
        return "";
    }
}
