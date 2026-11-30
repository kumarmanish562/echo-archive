package com.echoarchive.media.domain.exception;

/**
 * Exception thrown when upload session has expired
 */
public class UploadSessionExpiredException extends RuntimeException {
    public UploadSessionExpiredException(String sessionKey) {
        super("Upload session expired: " + sessionKey);
    }

    public UploadSessionExpiredException(UUID sessionId) {
        super("Upload session expired: " + sessionId);
    }
}
