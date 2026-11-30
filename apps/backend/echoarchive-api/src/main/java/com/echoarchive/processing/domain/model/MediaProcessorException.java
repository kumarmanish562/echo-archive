package com.echoarchive.processing.domain.model;

/**
 * Exception thrown during media processing
 */
public class MediaProcessorException extends RuntimeException {
    private final String errorCode;

    public MediaProcessorException(String message) {
        super(message);
        this.errorCode = "PROCESSING_ERROR";
    }

    public MediaProcessorException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public MediaProcessorException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = "PROCESSING_ERROR";
    }

    public MediaProcessorException(String message, Throwable cause, String errorCode) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
