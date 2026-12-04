package com.echoarchive.search.infrastructure.embedding;

import com.echoarchive.search.domain.model.IndexVersion;
import com.echoarchive.search.domain.port.EmbeddingProvider;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Registry of configured embedding providers enforcing strict model/version/dimension checks.
 * Prevents incompatible models from ever being compared inside the same index version.
 */
@Component
public class EmbeddingProviderRegistry {

    private final Map<String, EmbeddingProvider> providers = new LinkedHashMap<>();
    private final String defaultProviderId;

    public EmbeddingProviderRegistry(List<EmbeddingProvider> providerList, EmbeddingProperties properties) {
        for (EmbeddingProvider provider : providerList) {
            providers.put(provider.providerId(), provider);
        }
        this.defaultProviderId = properties.getActiveProvider();
    }

    public EmbeddingProvider getActiveProvider() {
        return getProvider(defaultProviderId);
    }

    public EmbeddingProvider getProvider(String providerId) {
        EmbeddingProvider provider = providers.get(providerId);
        if (provider == null) {
            throw new IllegalArgumentException("Unknown embedding provider: " + providerId);
        }
        return provider;
    }

    public EmbeddingProvider requireCompatibleForIndex(IndexVersion indexVersion) {
        EmbeddingProvider provider = getProvider(indexVersion.embeddingProvider());
        if (!Objects.equals(provider.modelName(), indexVersion.embeddingModel())
            || !Objects.equals(provider.modelVersion(), indexVersion.embeddingModelVersion())
            || provider.dimension() != indexVersion.embeddingDimension()) {
            throw new IllegalStateException(
                "Incompatible embedding runtime for index version " + indexVersion.versionNumber()
                    + ": index requires " + indexVersion.modelSignature()
                    + " but runtime provides " + provider.providerId() + ":" + provider.modelName()
                    + ":" + provider.modelVersion() + ":" + provider.dimension()
            );
        }
        return provider;
    }
}
