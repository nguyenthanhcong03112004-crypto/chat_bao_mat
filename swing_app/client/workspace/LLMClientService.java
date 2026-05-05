package client.workspace;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class LLMClientService {
    private static final String API_KEY = "YOUR_GEMINI_API_KEY"; // Dùng chung key hoặc key khác
    private static final String API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=" + API_KEY;

    public static String getGeminiResponse(String userPrompt) {
        System.out.println("[AI CLIENT] Đang gửi yêu cầu đến Gemini...");
        try {
            URL url = new URL(API_URL);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);

            JsonObject contents = new JsonObject();
            JsonArray partsArray = new JsonArray();
            JsonObject textPart = new JsonObject();
            textPart.addProperty("text", userPrompt);
            partsArray.add(textPart);
            contents.add("parts", partsArray);

            JsonArray contentsArray = new JsonArray();
            contentsArray.add(contents);

            JsonObject root = new JsonObject();
            root.add("contents", contentsArray);

            String jsonInput = new Gson().toJson(root);

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonInput.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int code = conn.getResponseCode();
            if (code == 200) {
                Scanner s = new Scanner(conn.getInputStream(), StandardCharsets.UTF_8).useDelimiter("\\A");
                String response = s.hasNext() ? s.next() : "";
                JsonObject responseJson = new Gson().fromJson(response, JsonObject.class);
                String result = responseJson.getAsJsonArray("candidates")
                        .get(0).getAsJsonObject()
                        .getAsJsonObject("content")
                        .getAsJsonArray("parts")
                        .get(0).getAsJsonObject()
                        .get("text").getAsString();
                System.out.println("[AI CLIENT] Đã nhận phản hồi từ AI.");
                return result;
            } else {
                System.err.println("[AI CLIENT] Lỗi code: " + code);
                return "Lỗi AI (Code: " + code + ")";
            }
        } catch (Exception e) {
            return "Lỗi kết nối AI: " + e.getMessage();
        }
    }
}
