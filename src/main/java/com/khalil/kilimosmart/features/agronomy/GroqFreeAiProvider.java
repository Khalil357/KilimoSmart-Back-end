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
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
@Order(2)
public class GroqFreeAiProvider implements AiVisionChatProvider {

    @Value("${ai.groq.api-key:}")
    private String configuredKey;

    @Value("${ai.groq.vision-model:meta-llama/llama-4-scout-17b-16e-instruct}")
    private String visionModel;

    @Value("${ai.groq.text-model:llama-3.3-70b-versatile}")
    private String textModel;

    private volatile String runtimeKey = "";
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public GroqFreeAiProvider(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    }

    @Override
    public String getKeyId() { return "groq"; }

    @Override
    public String getDisplayName() { return "GROQ_FREE_TIER (" + visionModel + ")"; }

    @Override
    public boolean isConfigured() { return !activeKey().isBlank(); }

    @Override
    public void updateRuntimeKey(String apiKey) {
        if (apiKey != null) this.runtimeKey = apiKey.trim();
    }

    public String getActiveApiKey() {
        return activeKey();
    }

    private String activeKey() {
        return !runtimeKey.isBlank() ? runtimeKey : (configuredKey != null ? configuredKey.trim() : "");
    }

    @Override
    public Optional<String> generateStructuredJson(String prompt, String imageDataUrl) {
        if (!isConfigured()) return Optional.empty();
        try {
            boolean hasImage = imageDataUrl != null && imageDataUrl.startsWith("data:image");
            String selectedModel = hasImage ? visionModel : textModel;
            Object contentObj = hasImage
                    ? List.of(Map.of("type", "text", "text", prompt),
                              Map.of("type", "image_url", "image_url", Map.of("url", imageDataUrl)))
                    : prompt;

            Map<String, Object> payload = Map.of(
                    "model", selectedModel,
                    "temperature", 0.2,
                    "response_format", Map.of("type", "json_object"),
                    "messages", List.of(Map.of("role", "user", "content", contentObj))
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
                    "model", textModel,
                    "temperature", 0.3,
                    "messages", List.of(Map.of("role", "user", "content", prompt))
            );
            return executeRequest(payload, 14);
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    private Optional<String> executeRequest(Map<String, Object> payload, int timeoutSec) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("https://api.groq.com/openai/v1/chat/completions"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + activeKey())
                .timeout(Duration.ofSeconds(timeoutSec))
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                .build();
        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() == 200) {
            JsonNode root = objectMapper.readTree(resp.body());
            String text = root.path("choices").path(0).path("message").path("content").asText("");
            if (!text.isBlank()) return Optional.of(text);
        }
        return Optional.empty();
    }
}
