package com.echoarchive.processing.domain.repository;

import java.time.Instant;
import java.util.Map;
import java.util.function.Function;

/**
 * Service interface for retry calculation
 */
public interface ProcessingRetryService {
    
    /**
     * Calculate next retry time based on attempt count
     */
    Instant calculateNextRetry(int attemptCount);
    
    /**
     * Check if a job is retryable
     */
    boolean isRetryable(int attemptCount, int maxAttempts);
    
    /**
     * Calculate retry delay in seconds
     */
    long calculateRetryDelay(int attemptCount);
}
