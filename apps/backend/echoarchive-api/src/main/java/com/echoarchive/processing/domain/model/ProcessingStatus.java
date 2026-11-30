package com.echoarchive.processing.domain.model;

/**
 * Processing status enumeration
 */
public enum ProcessingStatus {
    // Technical processing lifecycle
    QUEUED(false, false),
    RUNNING(false, false),
    COMPLETED(false, true),
    FAILED(true, true),
    CANCELLED(false, true),

    // Retry states
    RETRY_WAIT(false, false),

    // Review lifecycle
    REVIEW_PENDING(false, false),
    APPROVED(true, true),
    REJECTED(true, true);

    private final boolean terminal;
    private final boolean retryable;

    ProcessingStatus(boolean terminal, boolean retryable) {
        this.terminal = terminal;
        this.retryable = retryable;
    }

    public boolean isTerminal() {
        return terminal;
    }

    public boolean isRetriable() {
        return retryable;
    }
}
