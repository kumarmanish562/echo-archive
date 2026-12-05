package com.echoarchive.ai.infrastructure.persistence;

import com.echoarchive.ai.config.AiProperties;
import com.echoarchive.ai.domain.model.TooManyRequestsException;
import com.echoarchive.ai.domain.port.AiRateLimiter;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemorySlidingWindowRateLimiter implements AiRateLimiter {

    private final AiProperties properties;
    private final Map<String, Deque<Long>> buckets = new ConcurrentHashMap<>();

    public InMemorySlidingWindowRateLimiter(AiProperties properties) {
        this.properties = properties;
    }

    @Override
    public void checkAndConsume(UUID userId, UUID organizationId) {
        long nowMs = Instant.now().toEpochMilli();
        if (userId != null) {
            consumeKey("user:" + userId, Math.max(1, properties.getRateLimitPerMinuteUser()), nowMs,
                "User AI request rate limit exceeded (" + properties.getRateLimitPerMinuteUser() + "/min)");
        }
        if (organizationId != null) {
            consumeKey("org:" + organizationId, Math.max(1, properties.getRateLimitPerMinuteOrg()), nowMs,
                "Organization AI request rate limit exceeded (" + properties.getRateLimitPerMinuteOrg() + "/min)");
        }
    }

    private void consumeKey(String key, int limit, long nowMs, String errorMessage) {
        Deque<Long> deque = buckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (deque) {
            long cutoff = nowMs - 60_000L;
            while (!deque.isEmpty() && deque.peekFirst() < cutoff) {
                deque.pollFirst();
            }
            if (deque.size() >= limit) {
                throw new TooManyRequestsException(errorMessage);
            }
            deque.addLast(nowMs);
        }
    }
}
