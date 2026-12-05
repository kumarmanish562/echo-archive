package com.echoarchive.ai.domain.port;

import java.util.UUID;

public interface AiRateLimiter {

    void checkAndConsume(UUID userId, UUID organizationId);
}
