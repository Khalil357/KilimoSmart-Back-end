package com.khalil.kilimosmart.features.agronomy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
@Order(1)
public class GeminiFreeAiProvider implements AiVisionChatProvider {

    @Value("${ai.gemini.api-key:}")
    private String configuredKey;

    @Value("${ai.gemini.model:gemini-2.5-flash}")
    private String model;

    private volatile String runtimeKey = "";
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public GeminiFreeAiProvider(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    }

    @Override
    public String getKeyId() { return "gemini"; }

    @Override
    public String getDisplayName() { return "GEMINI_FREE_STUDIO (" + model + ")"; }

    @Override
    public boolean isConfigured() { return !activeKey().isBlank(); }

    @Override
    public void updateRuntimeKey(String apiKey) {
        if (apiKey != null) this.runtimeKey = apiKey.trim();
    }

    private String activeKey() {
        return !runtimeKey.isBlank() ? runtimeKey : (configuredKey != null ? configuredKey.trim() : "");
    }

    @Override
    public Optional<String> generateStructuredJson(String prompt, String imageDataUrl) {
        if (!isConfigured()) return Optional.empty();
        try {
            List<Map<String, Object>> parts = new ArrayList<>();
            parts.add(Map.of("text", prompt));
            if (imageDataUrl != null && imageDataUrl.contains("base64,")) {
                String[] split = imageDataUrl.split("base64,", 2);
                String mime = split[0].replace("data:", "").replace(";", "").trim();
                if (mime.isBlank()) mime = "image/jpeg";
                parts.add(Map.of("inline_data", Map.of("mime_type", mime, "data", split[1].trim())));
            }
            Map<String, Object> payload = Map.of(
                    "contents", List.of(Map.of("parts", parts)),
                    "generationConfig", Map.of("temperature", 0.2, "responseMimeType", "application/json")
            );
            return executeRequest(payload, 18);
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<String> generateText(String prompt) {
        if (!isConfigured()) return Optional.empty();
        try {
            Map<String, Object> payload = Map.of(
                    "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                    "generationConfig", Map.of("temperature", 0.3)
            );
            return executeRequest(payload, 14);
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    private Optional<String> executeRequest(Map<String, Object> payload, int timeoutSec) throws Exception {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + model
                + ":generateContent?key=" + activeKey();
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(timeoutSec))
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                .build();
        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() == 200) {
            JsonNode root = objectMapper.readTree(resp.body());
            String text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
            if (!text.isBlank()) return Optional.of(text);
        }
        return Optional.empty();
    }
}
