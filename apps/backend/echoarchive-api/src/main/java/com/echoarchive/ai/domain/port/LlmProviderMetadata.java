package com.echoarchive.ai.domain.port;

import java.util.Set;

public record LlmProviderMetadata(
    String providerId,
    String modelName,
    boolean supportsStructuredJson,
    boolean supportsStreaming,
    boolean localOnly,
    int maxContextTokens,
    Set<String> supportedLanguages
) {}
