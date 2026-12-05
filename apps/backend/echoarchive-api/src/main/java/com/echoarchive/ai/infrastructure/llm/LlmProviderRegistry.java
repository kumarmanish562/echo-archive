package com.echoarchive.ai.infrastructure.llm;

import com.echoarchive.ai.config.AiProperties;
import com.echoarchive.ai.domain.model.AiProviderException;
import com.echoarchive.ai.domain.port.LlmProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Selects only the explicitly configured LLM provider.
 * Never silently fails over across providers so data residency & user consent stay intact.
 */
@Component
public class LlmProviderRegistry {

    private final Map<String, LlmProvider> providersById;
    private final AiProperties properties;

    public LlmProviderRegistry(List<LlmProvider> providers, AiProperties properties) {
        this.providersById = providers.stream()
            .collect(Collectors.toMap(p -> p.metadata().providerId(), Function.identity()));
        this.properties = properties;
    }

    public LlmProvider activeProvider() {
        if (!properties.isEnabled()) {
            throw new AiProviderException("AI_DISABLED", "EchoArchive AI assistant is disabled by configuration", false);
        }
        String configured = properties.getProvider();
        LlmProvider provider = providersById.get(configured);
        if (provider == null) {
            throw new AiProviderException("UNKNOWN_PROVIDER", "Configured AI provider is not registered: " + configured, false);
        }
        return provider;
    }

    public Map<String, Boolean> healthSnapshot() {
        return providersById.entrySet().stream()
            .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().isHealthy()));
    }
}
