package com.echoarchive.processing.domain.exception;

import java.util.UUID;

/**
 * Exception thrown when job is already running
 */
public class JobAlreadyRunningException extends RuntimeException {
    public JobAlreadyRunningException(UUID jobId) {
        super("Job is already running: " + jobId);
    }
}
