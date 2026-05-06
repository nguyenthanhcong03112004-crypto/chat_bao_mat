package backend.util;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class AIChatService {
    private static final String API_URL = "http://localhost:11434/api/generate";
    private static final String MODEL_NAME = "qwen2.5:1.5b";

    public static String getAIResponse(String userPrompt) {
        backend.util.Logger.info("OllamaServer: Đang gửi yêu cầu đến Ollama API (" + MODEL_NAME + ")...");
        try {
            URL url = new URL(API_URL);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);

            // Ollama request format
            JsonObject root = new JsonObject();
            root.addProperty("model", MODEL_NAME);
            root.addProperty("prompt", userPrompt);
            root.addProperty("stream", false);

            String jsonInput = new Gson().toJson(root);

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonInput.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int code = conn.getResponseCode();
            if (code == 200) {
                Scanner s = new Scanner(conn.getInputStream(), StandardCharsets.UTF_8).useDelimiter("\\A");
                String response = s.hasNext() ? s.next() : "";
                
                // Parse Ollama response
                JsonObject responseJson = new Gson().fromJson(response, JsonObject.class);
                String result = responseJson.get("response").getAsString();
                
                backend.util.Logger.info("OllamaServer: Đã nhận phản hồi từ AI (" + result.length() + " ký tự)");
                return result;
            } else {
                backend.util.Logger.error("OllamaServer: Lỗi API Ollama - Code " + code, null);
                return "Lỗi AI (Code: " + code + "). Hãy đảm bảo Ollama đang chạy.";
            }
        } catch (Exception e) {
            backend.util.Logger.error("OllamaServer: Lỗi kết nối AI", e);
            return "Lỗi kết nối AI: " + e.getMessage();
        }
    }
}
