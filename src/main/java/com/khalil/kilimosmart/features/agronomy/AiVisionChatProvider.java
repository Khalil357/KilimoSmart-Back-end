package com.khalil.kilimosmart.features.agronomy;

import java.util.Optional;

/**
 * Open/Closed & Dependency Inversion: new AI providers (Gemini, Groq, Ollama, OpenAI) plug in
 * by implementing this contract without modifying AgronomyAiService.
 */
public interface AiVisionChatProvider {
    String getKeyId();
    String getDisplayName();
    boolean isConfigured();
    void updateRuntimeKey(String apiKey);
    Optional<String> generateStructuredJson(String prompt, String imageDataUrl);
    Optional<String> generateText(String prompt);
}
