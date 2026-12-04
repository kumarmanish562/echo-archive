package com.echoarchive.processing.domain.exception;

import java.util.UUID;

/**
 * Exception thrown when processing job is not found
 */
public class ProcessingJobNotFoundException extends RuntimeException {
    public ProcessingJobNotFoundException(UUID jobId) {
        super("Processing job not found: " + jobId);
    }
}
