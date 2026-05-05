package backend.util;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class AIChatService {
    private static final String API_KEY = "YOUR_GEMINI_API_KEY"; // Thay bằng API Key thực tế
    private static final String API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=" + API_KEY;

    public static String getGeminiResponse(String userPrompt) {
        backend.util.Logger.info("GeminiServer: Đang gửi yêu cầu đến Gemini API...");
        try {
            URL url = new URL(API_URL);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);

            // Tạo JSON request cho Gemini
            JsonObject content = new JsonObject();
            JsonArray parts = new JsonArray();
            JsonObject textPart = new JsonObject();
            textPart.addProperty("text", userPrompt);
            parts.add(textPart);
            content.add("parts", parts);
            
            JsonArray contents = new JsonArray();
            JsonObject contentObj = new JsonObject();
            contentObj.add("parts", parts);
            contents.add(contentObj);
            
            JsonObject root = new JsonObject();
            root.add("contents", contents);

            String jsonInput = new Gson().toJson(root);

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonInput.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int code = conn.getResponseCode();
            if (code == 200) {
                Scanner s = new Scanner(conn.getInputStream(), StandardCharsets.UTF_8).useDelimiter("\\A");
                String response = s.hasNext() ? s.next() : "";
                
                // Parse response
                JsonObject responseJson = new Gson().fromJson(response, JsonObject.class);
                String result = responseJson.getAsJsonArray("candidates")
                        .get(0).getAsJsonObject()
                        .getAsJsonObject("content")
                        .getAsJsonArray("parts")
                        .get(0).getAsJsonObject()
                        .get("text").getAsString();
                backend.util.Logger.info("GeminiServer: Đã nhận phản hồi từ AI (" + result.length() + " ký tự)");
                return result;
            } else {
                backend.util.Logger.error("GeminiServer: Lỗi API Gemini - Code " + code, null);
                return "Lỗi AI (Code: " + code + ")";
            }
        } catch (Exception e) {
            e.printStackTrace();
            return "Lỗi kết nối AI: " + e.getMessage();
        }
    }
}
