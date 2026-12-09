package com.echoarchive.discoveryintelligence.infrastructure.cache;

import com.echoarchive.discoveryintelligence.config.DiscoveryIntelligenceProperties;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceCachePort;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemoryDiscoveryIntelligenceCache implements DiscoveryIntelligenceCachePort {

    private record Entry(Object value, Instant expiresAt) {}

    private final Map<String, Entry> store = new ConcurrentHashMap<>();
    private final DiscoveryIntelligenceProperties properties;

    public InMemoryDiscoveryIntelligenceCache(DiscoveryIntelligenceProperties properties) {
        this.properties = properties;
    }

    @Override
    public <T> Optional<T> get(String key, Class<T> type) {
        if (!properties.getCache().isEnabled() || key == null) {
            return Optional.empty();
        }
        Entry e = store.get(key);
        if (e == null) {
            return Optional.empty();
        }
        if (Instant.now().isAfter(e.expiresAt())) {
            store.remove(key);
            return Optional.empty();
        }
        return type.isInstance(e.value()) ? Optional.of(type.cast(e.value())) : Optional.empty();
    }

    @Override
    public void put(String key, Object value) {
        if (!properties.getCache().isEnabled() || key == null || value == null) {
            return;
        }
        Instant expiresAt = Instant.now().plusSeconds(Math.max(5, properties.getCache().getTtlSeconds()));
        store.put(key, new Entry(value, expiresAt));
    }

    @Override
    public void invalidatePrefix(String prefix) {
        if (prefix == null) {
            return;
        }
        store.keySet().removeIf(k -> k.startsWith(prefix));
    }
}
