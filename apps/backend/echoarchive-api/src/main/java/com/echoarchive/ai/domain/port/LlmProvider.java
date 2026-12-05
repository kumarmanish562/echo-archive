package com.echoarchive.ai.domain.port;

/**
 * Provider-independent LLM execution port.
 */
public interface LlmProvider {

    LlmResponse generate(LlmRequest request);

    LlmProviderMetadata metadata();

    default boolean isHealthy() {
        return true;
    }
}
