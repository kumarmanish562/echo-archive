package com.echoarchive.analytics.domain.port;

import java.util.Optional;
import java.util.function.Supplier;

public interface AnalyticsCachePort {

    <T> T getOrCompute(String cacheKey, Supplier<T> supplier);

    <T> Optional<T> get(String cacheKey);

    void invalidateAll();

    void invalidateOrganization(java.util.UUID organizationId);
}
