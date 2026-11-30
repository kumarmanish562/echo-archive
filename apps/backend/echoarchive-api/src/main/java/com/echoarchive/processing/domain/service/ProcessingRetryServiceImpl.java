package com.echoarchive.processing.domain.service;

import com.echoarchive.processing.domain.repository.ProcessingRetryService;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Implementation of processing retry service
 */
@Service
public class ProcessingRetryServiceImpl implements ProcessingRetryService {
    
    private static final int INITIAL_DELAY_SECONDS = 30;
    private static final long MAX_DELAY_SECONDS = 1800; // 30 minutes
    
    @Override
    public Instant calculateNextRetry(int attemptCount) {
        long delay = calculateRetryDelay(attemptCount);
        return Instant.now().plus(delay, ChronoUnit.SECONDS);
    }
    
    @Override
    public boolean isRetryable(int attemptCount, int maxAttempts) {
        return attemptCount < maxAttempts;
    }
    
    @Override
    public long calculateRetryDelay(int attemptCount) {
        // Exponential backoff with jitter
        long baseDelay = INITIAL_DELAY_SECONDS * (long) Math.pow(2, attemptCount - 1);
        long jitter = (long) (Math.random() * baseDelay * 0.1); // 10% jitter
        
        return Math.min(baseDelay + jitter, MAX_DELAY_SECONDS);
    }
}
