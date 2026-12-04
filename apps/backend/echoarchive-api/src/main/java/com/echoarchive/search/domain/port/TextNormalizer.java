package com.echoarchive.search.domain.port;

/**
 * Versioned Unicode-safe text normalizer. Never mutates original source text.
 */
public interface TextNormalizer {

    String version();

    String normalize(String rawText);

    String sha256(String text);
}
