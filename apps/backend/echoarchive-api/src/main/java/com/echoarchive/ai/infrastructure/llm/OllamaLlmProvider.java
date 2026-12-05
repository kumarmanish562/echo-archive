package com.echoarchive.ai.infrastructure.llm;

import com.echoarchive.ai.config.AiProperties;
import com.echoarchive.ai.domain.model.AiProviderException;
import com.echoarchive.ai.domain.port.LlmProvider;
import com.echoarchive.ai.domain.port.LlmProviderMetadata;
import com.echoarchive.ai.domain.port.LlmRequest;
import com.echoarchive.ai.domain.port.LlmResponse;
import com.echoarchive.ai.domain.port.LlmResponse.GeneratedCitation;
import com.echoarchive.ai.domain.port.LlmResponse.GeneratedClaim;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.*;

/**
 * Local Ollama LLM adapter calling /api/chat with strict JSON structured output,
 * configurable timeout, bounded retry, and safe failure mapping.
 */
@Component
public class OllamaLlmProvider implements LlmProvider {

    public static final String PROVIDER_ID = "ollama";
    private static final Logger log = LoggerFactory.getLogger(OllamaLlmProvider.class);

    private final AiProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public OllamaLlmProvider(AiProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(Math.min(10_000, properties.getRequestTimeoutMs())))
            .build();
    }

    public OllamaLlmProvider(AiProperties properties, ObjectMapper objectMapper, HttpClient httpClient) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    @Override
    public LlmProviderMetadata metadata() {
        return new LlmProviderMetadata(
            PROVIDER_ID,
            properties.getModel(),
            true,
            properties.isStreamingEnabled(),
            true,
            properties.getMaxContextTokens(),
            properties.supportedLanguageSet()
        );
    }

    @Override
    public boolean isHealthy() {
        try {
            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(normalizeBaseUrl() + "/api/tags"))
                .timeout(Duration.ofSeconds(3))
                .GET()
                .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            return resp.statusCode() >= 200 && resp.statusCode() < 300;
        } catch (Exception ex) {
            return false;
        }
    }

    @Override
    public LlmResponse generate(LlmRequest request) {
        long startNs = System.nanoTime();
        int maxAttempts = Math.max(1, properties.getMaxRetries() + 1);
        AiProviderException lastError = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return executeSingleAttempt(request, startNs);
            } catch (AiProviderException ex) {
                lastError = ex;
                log.warn("Ollama attempt {}/{} failed [correlationId={} code={}]: {}",
                    attempt, maxAttempts, request.correlationId(), ex.getErrorCode(), ex.getMessage());
                if (!ex.isTimeout() && !"PROVIDER_UNAVAILABLE".equals(ex.getErrorCode())) {
                    throw ex;
                }
            }
        }
        throw lastError != null ? lastError
            : new AiProviderException("PROVIDER_ERROR", "Ollama generation failed", false);
    }

    private LlmResponse executeSingleAttempt(LlmRequest request, long startNs) {
        try {
            Map<String, Object> payload = Map.of(
                "model", properties.getModel(),
                "stream", false,
                "format", "json",
                "options", Map.of(
                    "num_predict", properties.getMaxOutputTokens(),
                    "temperature", 0.1
                ),
                "messages", List.of(
                    Map.of("role", "system", "content", request.systemInstructions()),
                    Map.of("role", "user", "content", request.assembledContext())
                )
            );

            HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(normalizeBaseUrl() + "/api/chat"))
                .timeout(Duration.ofMillis(properties.getRequestTimeoutMs()))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 429) {
                throw new AiProviderException("PROVIDER_RATE_LIMITED", "Local LLM rate limit reached", false);
            }
            if (response.statusCode() >= 500) {
                throw new AiProviderException("PROVIDER_UNAVAILABLE", "Ollama HTTP " + response.statusCode(), false);
            }
            if (response.statusCode() >= 400) {
                throw new AiProviderException("PROVIDER_BAD_REQUEST", "Ollama HTTP " + response.statusCode(), false);
            }

            JsonNode root = objectMapper.readTree(response.body());
            String content = root.path("message").path("content").asText("");
            if (content.isBlank()) {
                throw new AiProviderException("EMPTY_RESPONSE", "Ollama returned empty response", false);
            }

            JsonNode structured = parseStructuredContent(content);
            Map<String, Object> tokenUsage = Map.of(
                "inputTokens", root.path("prompt_eval_count").asInt(0),
                "outputTokens", root.path("eval_count").asInt(0)
            );
            long latencyMs = (System.nanoTime() - startNs) / 1_000_000L;
            return toLlmResponse(content, structured, request.responseLanguage(), tokenUsage, latencyMs);
        } catch (HttpTimeoutException ex) {
            throw new AiProviderException("PROVIDER_TIMEOUT", "Local LLM request timed out after " + properties.getRequestTimeoutMs() + "ms", true, ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AiProviderException("PROVIDER_INTERRUPTED", "Local LLM call interrupted", false, ex);
        } catch (IOException ex) {
            throw new AiProviderException("PROVIDER_UNAVAILABLE", "Local Ollama endpoint unreachable: " + ex.getMessage(), false, ex);
        }
    }

    private JsonNode parseStructuredContent(String rawContent) {
        String cleaned = rawContent.trim();
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.replaceAll("^```(?:json)?\\s*", "").replaceAll("\\s*```$", "").trim();
        }
        try {
            return objectMapper.readTree(cleaned);
        } catch (IOException ex) {
            throw new AiProviderException("INVALID_STRUCTURED_OUTPUT", "LLM did not produce valid JSON structure", false, ex);
        }
    }

    private LlmResponse toLlmResponse(
        String rawJson,
        JsonNode json,
        String fallbackLanguage,
        Map<String, Object> tokenUsage,
        long latencyMs
    ) {
        String answer = json.path("answer").asText("");
        if (answer.isBlank()) {
            throw new AiProviderException("INVALID_STRUCTURED_OUTPUT", "Structured JSON missing 'answer'", false);
        }
        String respLang = json.path("responseLanguage").asText(fallbackLanguage);
        String status = json.path("answerStatus").asText("SUPPORTED");

        List<GeneratedClaim> claims = new ArrayList<>();
        if (json.has("claims") && json.get("claims").isArray()) {
            int idx = 1;
            for (JsonNode c : json.get("claims")) {
                List<String> evIds = new ArrayList<>();
                if (c.has("evidenceIds") && c.get("evidenceIds").isArray()) {
                    c.get("evidenceIds").forEach(n -> evIds.add(n.asText()));
                }
                claims.add(new GeneratedClaim(
                    c.path("claimId").asText("claim-" + idx++),
                    c.path("text").asText(""),
                    evIds,
                    c.path("confidence").asText("SUPPORTED"),
                    Map.of()
                ));
            }
        }

        List<GeneratedCitation> citations = new ArrayList<>();
        if (json.has("citations") && json.get("citations").isArray()) {
            int idx = 1;
            for (JsonNode cit : json.get("citations")) {
                Map<String, Object> ref = new LinkedHashMap<>();
                if (cit.has("sourceReference") && cit.get("sourceReference").isObject()) {
                    cit.get("sourceReference").fields().forEachRemaining(e -> ref.put(e.getKey(), e.getValue().asText()));
                }
                citations.add(new GeneratedCitation(
                    cit.path("citationId").asText("citation-" + idx++),
                    cit.path("evidenceId").asText(""),
                    cit.path("recordId").isNull() ? null : cit.path("recordId").asText(null),
                    cit.path("chunkId").isNull() ? null : cit.path("chunkId").asText(null),
                    ref
                ));
            }
        }

        List<String> limitations = new ArrayList<>();
        if (json.has("limitations") && json.get("limitations").isArray()) {
            json.get("limitations").forEach(n -> limitations.add(n.asText()));
        }
        List<String> followUps = new ArrayList<>();
        if (json.has("followUpSuggestions") && json.get("followUpSuggestions").isArray()) {
            json.get("followUpSuggestions").forEach(n -> followUps.add(n.asText()));
        }

        return new LlmResponse(rawJson, answer, respLang, status, claims, citations, limitations, followUps, tokenUsage, latencyMs);
    }

    private String normalizeBaseUrl() {
        String base = properties.getBaseUrl() == null ? "http://localhost:11434" : properties.getBaseUrl().trim();
        return base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }
}
