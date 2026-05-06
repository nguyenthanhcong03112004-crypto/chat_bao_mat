package client.config;

import java.io.File;
import java.util.prefs.Preferences;

/**
 * L\u1edbp qu\u1ea3n l\u00fd c\u1ea5u h\u00ecnh \u1ee9ng d\u1ee5ng.
 * S\u1eed d\u1ee5ng Preferences API \u0111\u1ec3 l\u01b0u tr\u1eef c\u00e1c c\u00e0i \u0111\u1eb7t ng\u01b0\u1eddi d\u00f9ng nh\u01b0 \u0111\u01b0\u1eddng d\u1eabn l\u01b0u tr\u1eef.
 */
public class AppConfig {
    private static final String STORAGE_PATH_KEY = "securechat_local_storage_path";
    private static final Preferences prefs = Preferences.userNodeForPackage(AppConfig.class);

    /**
     * L\u1ea5y \u0111\u01b0\u1eddng d\u1eabn l\u01b0u tr\u1eef hi\u1ec7n t\u1ea1i. 
     * M\u1eb7c \u0111\u1ecbnh l\u00e0 th\u01b0 m\u1ee5c "SecureChatData" trong Home c\u1ee7a user.
     */
    public static String getStoragePath() {
        String defaultPath = System.getProperty("user.home") + File.separator + "SecureChatData";
        String path = prefs.get(STORAGE_PATH_KEY, defaultPath);
        
        File dir = new File(path);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return path;
    }

    /**
     * L\u01b0u l\u1ea1i \u0111\u01b0\u1eddng d\u1eabn m\u1edbi.
     */
    public static void setStoragePath(String path) {
        prefs.put(STORAGE_PATH_KEY, path);
    }
    
    /**
     * L\u1ea5y th\u01b0 m\u1ee5c con trong th\u01b0 m\u1ee5c l\u01b0u tr\u1eef.
     */
    public static File getSubDir(String subDirName) {
        File subDir = new File(getStoragePath(), subDirName);
        if (!subDir.exists()) {
            subDir.mkdirs();
        }
        return subDir;
    }
}
