package com.echoarchive.discovery.domain.port;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Authorization-aware cache abstraction with explicit invalidation on policy/visibility changes.
 */
public interface DiscoveryCachePort {

    <T> T getOrCompute(String cacheKey, Supplier<T> supplier);

    <T> Optional<T> get(String cacheKey);

    void invalidateAll();

    void invalidateByPrefix(String prefix);

    void invalidateForLocation(java.util.UUID locationId);

    long getInvalidationCount();
}
