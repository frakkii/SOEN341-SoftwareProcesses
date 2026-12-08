package com.example.demo.service;

import com.example.demo.exception.ApplicationException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

// Small client for Ollama's local /api/chat endpoint. The web browser never talks to Ollama:
// resume/profile data is sent from this backend to the configured Ollama host.
public class OllamaChatClient {

    private static final Logger log = LoggerFactory.getLogger(OllamaChatClient.class);
    private final RestClient client;
    // Keep an Ollama-specific mapper here instead of requiring a Spring ObjectMapper bean. This
    // also works when Jackson is on the classpath but Boot's Jackson auto-configuration is absent.
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OllamaChatClient(RestClient client) {
        this.client = client;
    }

    public <T> T ask(String model, String systemPrompt, String userPrompt, Class<T> outputType, int maxTokens,
                     String feature) {
        Map<String, Object> request = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)),
                // Qwen can emit its reasoning in message.thinking and leave message.content empty.
                // These features need a final JSON answer, not a reasoning-only response.
                "think", false,
                "stream", false,
                "format", "json",
                "options", Map.of("temperature", 0.1, "num_predict", maxTokens));

        String responseBody;
        try {
            // Read as text rather than asking RestClient to instantiate Jackson's abstract JsonNode.
            // Spring Boot 4 uses Jackson 3 for HTTP conversion, while this client uses Jackson 2 APIs.
            responseBody = client.post().uri("/api/chat").body(request).retrieve().body(String.class);
        } catch (RestClientException e) {
            log.warn("Could not call local Ollama for {}", feature, e);
            throw unavailable("The local AI couldn't be reached for " + feature
                    + ". Check that Ollama is running and the model is available.", e);
        }

        JsonNode response;
        try {
            response = responseBody == null ? null : objectMapper.readTree(responseBody);
        } catch (JsonProcessingException e) {
            log.warn("Ollama returned an invalid response envelope for {}", feature, e);
            throw unavailable("The local AI returned an unexpected answer for " + feature + ". Please try again.", e);
        }

        JsonNode message = response == null ? null : response.path("message");
        String content = message == null ? null : message.path("content").asText(null);
        if (content == null || content.isBlank()) {
            // Avoid logging the prompt, resume, or model's thinking content: those may contain
            // sensitive personal data. Metadata helps distinguish empty output from a bad response.
            int thinkingLength = message == null ? 0 : message.path("thinking").asText("").length();
            String doneReason = response == null ? "unknown" : response.path("done_reason").asText("unknown");
            log.warn("Ollama returned empty content for {} (model={}, thinkingLength={}, doneReason={})",
                    feature, model, thinkingLength, doneReason);
            throw unavailable("The local AI returned no final answer for " + feature
                    + ". Please try again. Check that Ollama supports the think=false option and that the model is available.");
        }
        try {
            return objectMapper.readValue(content, outputType);
        } catch (JsonProcessingException e) {
            log.warn("Ollama returned invalid JSON for {}", feature, e);
            throw unavailable("The local AI returned an unexpected answer for " + feature + ". Please try again.", e);
        }
    }

    static String safeData(String value) {
        return value == null ? "" : value.replace('<', '‹').replace('>', '›');
    }

    private static ApplicationException unavailable(String message) {
        return new ApplicationException(HttpStatus.SERVICE_UNAVAILABLE, message);
    }

    private static ApplicationException unavailable(String message, Throwable cause) {
        return new ApplicationException(HttpStatus.SERVICE_UNAVAILABLE, message, cause);
    }
}
