package com.echoarchive.search.infrastructure.embedding;

import com.echoarchive.search.domain.port.EmbeddingProvider;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/**
 * Deterministic local Unicode character n-gram & token feature-hashing embedding provider.
 * Used for offline local tests and CI pipelines when no external Ollama/TEI server is running.
 * Validates language support and vector dimensions identically to neural providers.
 */
public class LocalFeatureHashEmbeddingProvider implements EmbeddingProvider {

    private final EmbeddingProperties properties;

    public LocalFeatureHashEmbeddingProvider(EmbeddingProperties properties) {
        this.properties = properties;
    }

    @Override
    public String providerId() {
        return "feature-hash-local";
    }

    @Override
    public String modelName() {
        return properties.getFeatureHash().getModelName();
    }

    @Override
    public String modelVersion() {
        return properties.getFeatureHash().getModelVersion();
    }

    @Override
    public int dimension() {
        return properties.getFeatureHash().getDimension();
    }

    @Override
    public Set<String> supportedLanguages() {
        return Collections.unmodifiableSet(properties.getFeatureHash().getSupportedLanguages());
    }

    @Override
    public float[] embed(String text, String languageCode) {
        if (!supportsLanguage(languageCode)) {
            throw new IllegalArgumentException("Unsupported language '" + languageCode + "' for provider " + providerId());
        }
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Cannot embed blank text");
        }
        int dim = dimension();
        float[] vec = new float[dim];
        String lower = text.toLowerCase(Locale.ROOT).trim();

        // Word-level features (higher weight) + character 3-5-gram features (morphological/script resilience)
        String[] tokens = lower.split("[\\s\\p{Punct}]+");
        for (String token : tokens) {
            if (token.isBlank()) continue;
            addFeature(vec, "w:" + token, 2.0f);
            for (int n = 3; n <= 4; n++) {
                if (token.length() >= n) {
                    for (int i = 0; i <= token.length() - n; i++) {
                        addFeature(vec, "c" + n + ":" + token.substring(i, i + n), 1.0f);
                    }
                }
            }
        }

        double normSq = 0.0;
        for (float v : vec) {
            normSq += (double) v * v;
        }
        if (normSq == 0.0) {
            addFeature(vec, "raw:" + lower, 1.0f);
            normSq = 1.0;
        }
        double norm = Math.sqrt(normSq);
        for (int i = 0; i < dim; i++) {
            vec[i] = (float) (vec[i] / norm);
        }
        return vec;
    }

    @Override
    public List<float[]> embedBatch(List<EmbeddingInput> inputs) {
        if (inputs == null || inputs.isEmpty()) {
            return List.of();
        }
        List<float[]> out = new ArrayList<>(inputs.size());
        for (EmbeddingInput input : inputs) {
            out.add(embed(input.text(), input.languageCode()));
        }
        return out;
    }

    private void addFeature(float[] vec, String feature, float weight) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(feature.getBytes(StandardCharsets.UTF_8));
            int bucket = Math.floorMod(((hash[0] & 0xFF) << 24) | ((hash[1] & 0xFF) << 16) | ((hash[2] & 0xFF) << 8) | (hash[3] & 0xFF), vec.length);
            float sign = (hash[4] & 1) == 0 ? 1.0f : -1.0f;
            vec[bucket] += sign * weight;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
