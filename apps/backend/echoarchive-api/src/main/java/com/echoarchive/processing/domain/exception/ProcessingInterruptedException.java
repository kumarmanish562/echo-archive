package com.echoarchive.processing.domain.exception;

/**
 * Exception thrown when processing is interrupted
 */
public class ProcessingInterruptedException extends RuntimeException {
    public ProcessingInterruptedException(String message) {
        super(message);
    }

    public ProcessingInterruptedException(String message, Throwable cause) {
        super(message, cause);
    }
}
