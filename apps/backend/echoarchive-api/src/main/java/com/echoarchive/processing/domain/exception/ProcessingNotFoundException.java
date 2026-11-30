package com.echoarchive.processing.domain.exception;

/**
 * Exception thrown when processing result is not found
 */
public class ProcessingNotFoundException extends RuntimeException {
    public ProcessingNotFoundException(String message) {
        super(message);
    }
}
