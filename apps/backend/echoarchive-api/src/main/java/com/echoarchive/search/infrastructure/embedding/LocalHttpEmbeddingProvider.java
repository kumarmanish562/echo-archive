package com.echoarchive.search.infrastructure.embedding;

import com.echoarchive.search.domain.port.EmbeddingProvider;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

/**
 * Production HTTP client for local embedding runtimes (Ollama /api/embed or TEI /v1/embeddings).
 * Enforces timeouts, exponential backoff retries, batching, language support checks,
 * and strict vector dimension verification.
 */
public class LocalHttpEmbeddingProvider implements EmbeddingProvider {

    private static final Logger log = LoggerFactory.getLogger(LocalHttpEmbeddingProvider.class);

    private final EmbeddingProperties properties;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public LocalHttpEmbeddingProvider(EmbeddingProperties properties, ObjectMapper objectMapper) {
        this(
            properties,
            objectMapper,
            HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(properties.getTimeoutMs()))
                .build()
        );
    }

    public LocalHttpEmbeddingProvider(EmbeddingProperties properties, ObjectMapper objectMapper, HttpClient httpClient) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    @Override
    public String providerId() {
        return "local-http";
    }

    @Override
    public String modelName() {
        return properties.getLocalHttp().getModelName();
    }

    @Override
    public String modelVersion() {
        return properties.getLocalHttp().getModelVersion();
    }

    @Override
    public int dimension() {
        return properties.getLocalHttp().getDimension();
    }

    @Override
    public Set<String> supportedLanguages() {
        return Collections.unmodifiableSet(properties.getLocalHttp().getSupportedLanguages());
    }

    @Override
    public float[] embed(String text, String languageCode) {
        List<float[]> results = embedBatch(List.of(new EmbeddingInput(text, languageCode)));
        return results.get(0);
    }

    @Override
    public List<float[]> embedBatch(List<EmbeddingInput> inputs) {
        if (inputs == null || inputs.isEmpty()) {
            return List.of();
        }
        for (EmbeddingInput input : inputs) {
            if (!supportsLanguage(input.languageCode())) {
                throw new IllegalArgumentException(
                    "Unsupported language '" + input.languageCode() + "' for embedding model " + modelName()
                );
            }
            if (input.text() == null || input.text().isBlank()) {
                throw new IllegalArgumentException("Cannot embed blank text");
            }
        }

        int batchSize = Math.max(1, properties.getBatchSize());
        List<float[]> allVectors = new ArrayList<>(inputs.size());
        for (int i = 0; i < inputs.size(); i += batchSize) {
            List<EmbeddingInput> slice = inputs.subList(i, Math.min(i + batchSize, inputs.size()));
            allVectors.addAll(executeBatchWithRetry(slice));
        }
        return allVectors;
    }

    private List<float[]> executeBatchWithRetry(List<EmbeddingInput> batch) {
        int maxAttempts = Math.max(1, properties.getMaxRetries());
        Exception lastFailure = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return callEndpoint(batch);
            } catch (IllegalArgumentException validationError) {
                throw validationError;
            } catch (Exception ex) {
                lastFailure = ex;
                log.warn("Embedding batch attempt {}/{} failed for model {}: {}", attempt, maxAttempts, modelName(), ex.getMessage());
                if (attempt < maxAttempts) {
                    try {
                        Thread.sleep(properties.getRetryBackoffMs() * attempt);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException("Interrupted during embedding retry backoff", ie);
                    }
                }
            }
        }
        throw new IllegalStateException("Local embedding runtime failed after " + maxAttempts + " attempts", lastFailure);
    }

    private List<float[]> callEndpoint(List<EmbeddingInput> batch) throws Exception {
        var cfg = properties.getLocalHttp();
        List<String> texts = batch.stream().map(EmbeddingInput::text).toList();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", cfg.getModelName());
        payload.put("input", texts);

        String body = objectMapper.writeValueAsString(payload);
        String url = cfg.getBaseUrl().replaceAll("/+$", "") + cfg.getEndpointPath();

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .timeout(Duration.ofMillis(properties.getTimeoutMs()))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("Embedding endpoint HTTP " + response.statusCode() + ": " + response.body());
        }

        JsonNode root = objectMapper.readTree(response.body());
        List<float[]> vectors = parseVectors(root, texts.size());
        if (vectors.size() != texts.size()) {
            throw new IllegalStateException("Expected " + texts.size() + " embeddings, got " + vectors.size());
        }
        return vectors;
    }

    private List<float[]> parseVectors(JsonNode root, int expectedCount) {
        List<float[]> vectors = new ArrayList<>(expectedCount);
        if (root.has("embeddings") && root.get("embeddings").isArray()) {
            for (JsonNode vecNode : root.get("embeddings")) {
                vectors.add(toValidatedFloatArray(vecNode));
            }
            return vectors;
        }
        if (root.has("data") && root.get("data").isArray()) {
            for (JsonNode item : root.get("data")) {
                vectors.add(toValidatedFloatArray(item.get("embedding")));
            }
            return vectors;
        }
        throw new IllegalStateException("Unrecognized embedding response format from local runtime");
    }

    private float[] toValidatedFloatArray(JsonNode arrayNode) {
        if (arrayNode == null || !arrayNode.isArray()) {
            throw new IllegalStateException("Missing embedding vector array in response");
        }
        int expectedDim = dimension();
        if (arrayNode.size() != expectedDim) {
            throw new IllegalArgumentException(
                "Embedding dimension mismatch for model " + modelName() + ": expected " + expectedDim + ", got " + arrayNode.size()
            );
        }
        float[] vector = new float[expectedDim];
        double normSq = 0.0;
        for (int i = 0; i < expectedDim; i++) {
            float val = (float) arrayNode.get(i).asDouble();
            if (Float.isNaN(val) || Float.isInfinite(val)) {
                throw new IllegalArgumentException("Embedding contains non-finite value at index " + i);
            }
            vector[i] = val;
            normSq += (double) val * val;
        }
        if (normSq == 0.0) {
            throw new IllegalArgumentException("Embedding runtime returned zero-norm vector");
        }
        return l2Normalize(vector, normSq);
    }

    private float[] l2Normalize(float[] vector, double normSq) {
        double norm = Math.sqrt(normSq);
        float[] normalized = new float[vector.length];
        for (int i = 0; i < vector.length; i++) {
            normalized[i] = (float) (vector[i] / norm);
        }
        return normalized;
    }
}
