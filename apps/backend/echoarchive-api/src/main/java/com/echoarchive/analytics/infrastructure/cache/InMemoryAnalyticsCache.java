package com.echoarchive.analytics.infrastructure.cache;

import com.echoarchive.analytics.config.AnalyticsProperties;
import com.echoarchive.analytics.domain.port.AnalyticsCachePort;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

@Component
public class InMemoryAnalyticsCache implements AnalyticsCachePort {

    private final AnalyticsProperties properties;
    private final ConcurrentHashMap<String, CacheEntry> store = new ConcurrentHashMap<>();

    public InMemoryAnalyticsCache(AnalyticsProperties properties) {
        this.properties = properties;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getOrCompute(String cacheKey, Supplier<T> supplier) {
        if (!properties.isCacheEnabled() || cacheKey == null) {
            return supplier.get();
        }
        Optional<T> hit = get(cacheKey);
        if (hit.isPresent()) {
            return hit.get();
        }
        T val = supplier.get();
        if (val != null) {
            store.put(cacheKey, new CacheEntry(val, Instant.now().plusSeconds(Math.max(properties.getCacheTtlSeconds(), 5))));
        }
        return val;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> Optional<T> get(String cacheKey) {
        if (!properties.isCacheEnabled() || cacheKey == null) {
            return Optional.empty();
        }
        CacheEntry entry = store.get(cacheKey);
        if (entry == null) {
            return Optional.empty();
        }
        if (Instant.now().isAfter(entry.expiresAt())) {
            store.remove(cacheKey);
            return Optional.empty();
        }
        return Optional.of((T) entry.value());
    }

    @Override
    public void invalidateAll() {
        store.clear();
    }

    @Override
    public void invalidateOrganization(UUID organizationId) {
        store.clear();
    }

    private record CacheEntry(Object value, Instant expiresAt) {}
}
