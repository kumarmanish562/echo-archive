package com.echoarchive.discoveryintelligence.domain.port;

import java.util.Optional;

public interface DiscoveryIntelligenceCachePort {

    <T> Optional<T> get(String key, Class<T> type);

    void put(String key, Object value);

    void invalidatePrefix(String prefix);
}
