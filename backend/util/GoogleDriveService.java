package backend.util;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.FileContent;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.FileList;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Collections;
import java.util.List;

public class GoogleDriveService {
    private static final String APPLICATION_NAME = "SecureMultiChat";
    private static final JsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();
    private static String getTokensDirectoryPath() {
        return client.config.AppConfig.getStoragePath() + java.io.File.separator + "tokens" + java.io.File.separator + "drive";
    }
    private static final List<String> SCOPES = Collections.singletonList(DriveScopes.DRIVE_FILE);
    private static final String CREDENTIALS_FILE_PATH = "client_secret_453949755251-ho5tce30j64ebn3fcamvni2jl5uu30pb.apps.googleusercontent.com.json";

    private static Drive getDriveService() throws Exception {
        final HttpTransport HTTP_TRANSPORT = GoogleNetHttpTransport.newTrustedTransport();
        InputStream in = new java.io.FileInputStream(CREDENTIALS_FILE_PATH);
        GoogleClientSecrets clientSecrets = GoogleClientSecrets.load(JSON_FACTORY, new InputStreamReader(in));

        GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                HTTP_TRANSPORT, JSON_FACTORY, clientSecrets, SCOPES)
                .setDataStoreFactory(new FileDataStoreFactory(new java.io.File(getTokensDirectoryPath())))
                .setAccessType("offline")
                .build();

        LocalServerReceiver receiver = new LocalServerReceiver.Builder().setPort(8889).build();
        Credential credential = new AuthorizationCodeInstalledApp(flow, receiver).authorize("user");

        return new Drive.Builder(HTTP_TRANSPORT, JSON_FACTORY, credential)
                .setApplicationName(APPLICATION_NAME)
                .build();
    }

    public static String uploadFile(java.io.File localFile) throws Exception {
        Drive service = getDriveService();
        File fileMetadata = new File();
        fileMetadata.setName(localFile.getName());

        FileContent mediaContent = new FileContent(null, localFile);
        backend.util.Logger.info("GoogleDrive: Đang tải lên tệp: " + fileMetadata.getName());
        File file = service.files().create(fileMetadata, mediaContent)
                .setFields("id, webViewLink")
                .execute();
        backend.util.Logger.info("GoogleDrive: Tải lên thành công. ID: " + file.getId());
        
        // Make file readable by anyone with the link (optional/simplified)
        // service.permissions().create(file.getId(), new Permission().setRole("reader").setType("anyone")).execute();

        return file.getWebViewLink();
    }

    public static List<File> listRecentFiles() throws Exception {
        backend.util.Logger.info("GoogleDrive: Đang lấy danh sách tệp gần đây...");
        Drive service = getDriveService();
        FileList result = service.files().list()
                .setPageSize(10)
                .setFields("nextPageToken, files(id, name, webViewLink)")
                .execute();
        List<File> files = result.getFiles();
        backend.util.Logger.info("GoogleDrive: Đã lấy " + (files != null ? files.size() : 0) + " tệp.");
        return files;
    }

    public static boolean isAuthorized() {
        try {
            java.io.File tokenDir = new java.io.File(getTokensDirectoryPath());
            if (!tokenDir.exists()) return false;
            String[] files = tokenDir.list();
            return files != null && files.length > 0;
        } catch (Exception e) {
            return false;
        }
    }

    public static void unlinkAccount() {
        try {
            java.io.File tokenDir = new java.io.File(getTokensDirectoryPath());
            if (tokenDir.exists()) {
                for (java.io.File f : tokenDir.listFiles()) f.delete();
            }
            backend.util.Logger.info("GoogleDrive: Đã hủy liên kết tài khoản (Xóa Tokens).");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
