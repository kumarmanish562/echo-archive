package com.echoarchive.discovery.infrastructure.cache;

import com.echoarchive.discovery.config.DiscoveryProperties;
import com.echoarchive.discovery.domain.port.DiscoveryCachePort;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/**
 * Authorization-aware in-memory TTL cache for spatial/timeline discovery responses.
 * Always invalidated immediately when geographic disclosure policies or archive visibility change.
 */
@Component
public class InMemoryDiscoveryCache implements DiscoveryCachePort {

    private final DiscoveryProperties properties;
    private final ConcurrentHashMap<String, CacheEntry> store = new ConcurrentHashMap<>();
    private final AtomicLong invalidationCount = new AtomicLong(0);

    public InMemoryDiscoveryCache(DiscoveryProperties properties) {
        this.properties = properties;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getOrCompute(String cacheKey, Supplier<T> supplier) {
        if (!properties.getCache().isEnabled() || cacheKey == null) {
            return supplier.get();
        }
        Optional<T> existing = get(cacheKey);
        if (existing.isPresent()) {
            return existing.get();
        }
        T computed = supplier.get();
        if (computed != null) {
            Instant expiresAt = Instant.now().plusSeconds(Math.max(properties.getCache().getTtlSeconds(), 5));
            store.put(cacheKey, new CacheEntry(computed, expiresAt));
        }
        return computed;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> Optional<T> get(String cacheKey) {
        if (!properties.getCache().isEnabled() || cacheKey == null) {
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
        invalidationCount.incrementAndGet();
    }

    @Override
    public void invalidateByPrefix(String prefix) {
        if (prefix == null) return;
        store.keySet().removeIf(k -> k.startsWith(prefix));
        invalidationCount.incrementAndGet();
    }

    @Override
    public void invalidateForLocation(UUID locationId) {
        // Map/cluster/timeline caches may all reflect a location's visibility, so clear spatial & period views cleanly.
        store.clear();
        invalidationCount.incrementAndGet();
    }

    @Override
    public long getInvalidationCount() {
        return invalidationCount.get();
    }

    private record CacheEntry(Object value, Instant expiresAt) {}
}
