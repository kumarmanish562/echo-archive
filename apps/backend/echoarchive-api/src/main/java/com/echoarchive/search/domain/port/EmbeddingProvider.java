package com.echoarchive.search.domain.port;

import java.util.List;
import java.util.Set;

/**
 * Embedding provider abstraction supporting local neural runtimes (Ollama / TEI)
 * and deterministic test providers while enforcing strict model/dimension/language checks.
 */
public interface EmbeddingProvider {

    String providerId();

    String modelName();

    String modelVersion();

    int dimension();

    Set<String> supportedLanguages();

    default boolean supportsLanguage(String languageCode) {
        if (languageCode == null || languageCode.isBlank()) {
            return false;
        }
        String normalized = languageCode.trim().toLowerCase();
        return supportedLanguages().contains("*") || supportedLanguages().contains(normalized);
    }

    float[] embed(String text, String languageCode);

    List<float[]> embedBatch(List<EmbeddingInput> inputs);

    record EmbeddingInput(String text, String languageCode) {}
}
