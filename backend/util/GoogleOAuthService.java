package backend.util;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.oauth2.Oauth2;
import com.google.api.services.oauth2.model.Userinfo;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.List;

public class GoogleOAuthService {
    private static final String APPLICATION_NAME = "SecureMultiChat";
    private static final JsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();
    private static String getTokensDirectoryPath() {
        return client.config.AppConfig.getStoragePath() + java.io.File.separator + "tokens" + java.io.File.separator + "oauth2";
    }
    private static final List<String> SCOPES = Arrays.asList(
            "https://www.googleapis.com/auth/userinfo.email",
            "https://www.googleapis.com/auth/userinfo.profile"
    );
    private static final String CREDENTIALS_FILE_PATH = "client_secret_453949755251-ho5tce30j64ebn3fcamvni2jl5uu30pb.apps.googleusercontent.com.json";

    public static Userinfo authenticate() throws Exception {
        final HttpTransport HTTP_TRANSPORT = GoogleNetHttpTransport.newTrustedTransport();
        
        InputStream in = new java.io.FileInputStream(CREDENTIALS_FILE_PATH);
        if (in == null) {
            throw new java.io.FileNotFoundException("File not found: " + CREDENTIALS_FILE_PATH);
        }
        GoogleClientSecrets clientSecrets = GoogleClientSecrets.load(JSON_FACTORY, new InputStreamReader(in));

        GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                HTTP_TRANSPORT, JSON_FACTORY, clientSecrets, SCOPES)
                .setDataStoreFactory(new FileDataStoreFactory(new java.io.File(getTokensDirectoryPath())))
                .setAccessType("offline")
                .build();

        backend.util.Logger.info("GoogleOAuth: B\u1eaft \u0111\u1ea7u x\u00e1c th\u1ef1c ng\u01b0\u1eddi d\u00f9ng...");
        LocalServerReceiver receiver = new LocalServerReceiver.Builder()
                .setHost("127.0.0.1")
                .setPort(8888)
                .build();
        backend.util.Logger.info("GoogleOAuth: LocalServerReceiver \u0111\u00e3 s\u1eb9t up t\u1ea1i 127.0.0.1:8888. \u0110ang g\u1ecdi authorize()...");
        
        Credential credential;
        try {
            backend.util.Logger.info("GoogleOAuth: \u0110ang g\u1ecdi authorize() - B\u01b0\u1edbc n\u00e0y s\u1ebd m\u1edf Tr\u00ecnh duy\u1ec7t...");
            credential = new AuthorizationCodeInstalledApp(flow, receiver).authorize("user");
            backend.util.Logger.info("GoogleOAuth: X\u00e1c th\u1ef1c th\u00e0nh c\u00f4ng. \u0110\u00e3 nh\u1eadn \u0111\u01b0\u1ee3c Access Token.");
        } catch (Throwable t) {
            backend.util.Logger.error("GoogleOAuth: L\u1ed6I NGHI\u1ec0M TR\u1eccNG trong authorize()", (t instanceof Exception ? (Exception)t : new Exception(t.toString())));
            t.printStackTrace();
            throw new Exception("L\u1ed7i OAuth: " + t.getMessage());
        }

        Oauth2 oauth2 = new Oauth2.Builder(new com.google.api.client.http.javanet.NetHttpTransport(), JSON_FACTORY, credential).setApplicationName("SecureMultiChat").build();
        Userinfo userInfo = oauth2.userinfo().get().execute();
        backend.util.Logger.info("GoogleOAuth: \u0110\u00e3 l\u1ea5y th\u00f4ng tin ng\u01b0\u1eddi d\u00f9ng t\u1eeb API: " + userInfo.getEmail() + " (ID: " + userInfo.getId() + ")");
        return userInfo;
    }
}
