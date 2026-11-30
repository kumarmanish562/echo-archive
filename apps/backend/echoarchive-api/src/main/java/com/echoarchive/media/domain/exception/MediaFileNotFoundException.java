package com.echoarchive.media.domain.exception;

/**
 * Exception thrown when media file is not found
 */
public class MediaFileNotFoundException extends RuntimeException {
    public MediaFileNotFoundException(String objectKey) {
        super("Media file not found: " + objectKey);
    }

    public MediaFileNotFoundException(UUID id) {
        super("Media asset not found: " + id);
    }
}
