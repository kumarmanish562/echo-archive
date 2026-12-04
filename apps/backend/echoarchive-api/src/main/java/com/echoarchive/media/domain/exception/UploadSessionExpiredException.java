package com.echoarchive.media.domain.exception;

import java.util.UUID;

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
