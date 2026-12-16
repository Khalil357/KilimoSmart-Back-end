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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Connects Spring Boot to the Python FastAPI ai-engine (ONNX Vision + Pembejeo Verifier + Semantic RAG).
 * Gracefully returns Optional.empty() if the local Python service is not running.
 */
@Component
@Order(3)
public class LocalMlAiProvider implements AiVisionChatProvider {

    private static final Pattern CASE_TYPE_PATTERN = Pattern.compile("Task Mode:\\s*(\\S+)");
    private static final Pattern REGION_CROP_PATTERN = Pattern.compile("Region in Tanzania:\\s*([^|\\n]+)\\|\\s*Crop/Subject:\\s*([^\\n]+)");
    private static final Pattern NOTES_PATTERN = Pattern.compile("Farmer's Observation / Label Text:\\s*([^\\n]+)");
    private static final Pattern QUESTION_PATTERN = Pattern.compile("Swali la Mkulima:\\s*\"([^\"]+)\"");
    private static final Pattern LANG_PATTERN = Pattern.compile("Lugha ya kujibu:\\s*(sw|en)");

    @Value("${ai.local-ml.enabled:true}")
    private boolean enabled;

    @Value("${ai.local-ml.url:http://localhost:8001}")
    private String baseUrl;

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public LocalMlAiProvider(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
    }

    @Override
    public String getKeyId() {
        return "local-ml";
    }

    @Override
    public String getDisplayName() {
        return "LOCAL_PYTHON_ML_ENGINE (" + baseUrl + ")";
    }

    @Override
    public boolean isConfigured() {
        return enabled && baseUrl != null && !baseUrl.isBlank();
    }

    @Override
    public void updateRuntimeKey(String apiKey) {
        // Local Python ML engine requires no API key
    }

    @Override
    public Optional<String> generateStructuredJson(String prompt, String imageDataUrl) {
        if (!isConfigured()) return Optional.empty();
        try {
            String caseType = extract(CASE_TYPE_PATTERN, prompt, 1, "CROP_DIAGNOSIS");
            String region = extract(REGION_CROP_PATTERN, prompt, 1, "Morogoro").trim();
            String cropName = extract(REGION_CROP_PATTERN, prompt, 2, "Mahindi (Maize)").trim();
            String farmerNotes = extract(NOTES_PATTERN, prompt, 1, "").trim();

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("caseType", caseType);
            payload.put("cropName", cropName);
            payload.put("region", region);
            payload.put("farmerNotes", farmerNotes);
            if (imageDataUrl != null && !imageDataUrl.isBlank()) {
                payload.put("imageDataUrl", imageDataUrl);
            }

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl.replaceAll("/$", "") + "/vision/diagnose"))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(6))
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200 && resp.body() != null && !resp.body().isBlank()) {
                return Optional.of(resp.body());
            }
        } catch (Exception ignored) {
            // Fast fallback when ai-engine server is offline
        }
        return Optional.empty();
    }

    @Override
    public Optional<String> generateText(String prompt) {
        if (!isConfigured()) return Optional.empty();
        try {
            String question = extract(QUESTION_PATTERN, prompt, 1, prompt);
            String lang = extract(LANG_PATTERN, prompt, 1, "sw");

            Map<String, Object> payload = Map.of(
                    "question", question,
                    "lang", lang,
                    "topK", 2
            );

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl.replaceAll("/$", "") + "/rag/query"))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(6))
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200) {
                JsonNode root = objectMapper.readTree(resp.body());
                String answer = root.path("answer").asText("");
                if (!answer.isBlank()) return Optional.of(answer);
            }
        } catch (Exception ignored) {
            // Fast fallback when ai-engine server is offline
        }
        return Optional.empty();
    }

    public Optional<Map<String, Object>> transcribeAudio(String audioDataUrl, String mimeType, String lang, String groqApiKey) {
        if (!isConfigured()) return Optional.empty();
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("audioDataUrl", audioDataUrl);
            payload.put("mimeType", mimeType != null && !mimeType.isBlank() ? mimeType : "audio/webm");
            payload.put("lang", lang != null && !lang.isBlank() ? lang : "sw");
            if (groqApiKey != null && !groqApiKey.isBlank()) {
                payload.put("groqApiKey", groqApiKey);
            }

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl.replaceAll("/$", "") + "/voice/transcribe"))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(18))
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200) {
                JsonNode n = objectMapper.readTree(resp.body());
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("transcript", n.path("transcript").asText(""));
                out.put("language", n.path("language").asText(lang));
                out.put("provider", n.path("provider").asText("local-ml-whisper"));
                if (!n.path("warningSw").isMissingNode() && !n.path("warningSw").isNull()) {
                    out.put("warningSw", n.path("warningSw").asText());
                }
                if (!n.path("warningEn").isMissingNode() && !n.path("warningEn").isNull()) {
                    out.put("warningEn", n.path("warningEn").asText());
                }
                return Optional.of(out);
            }
        } catch (Exception ignored) {
            // fallback handled by AgronomyAiService
        }
        return Optional.empty();
    }

    private String extract(Pattern p, String text, int group, String fallback) {
        if (text == null) return fallback;
        Matcher m = p.matcher(text);
        return m.find() ? m.group(group) : fallback;
    }
}
