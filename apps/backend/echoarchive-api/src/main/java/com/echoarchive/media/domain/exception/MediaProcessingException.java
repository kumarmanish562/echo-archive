package com.echoarchive.media.domain.exception;

/**
 * Exception thrown during media processing
 */
public class MediaProcessingException extends RuntimeException {
    public MediaProcessingException(String message) {
        super(message);
    }

    public MediaProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
}
