package com.echoarchive.translation.domain.exception;

import java.util.UUID;

/**
 * Exception thrown when translation version conflict occurs
 */
public class TranslationVersionConflictException extends RuntimeException {
    public TranslationVersionConflictException(UUID translationId, int expectedVersion, int actualVersion) {
        super("Version conflict for translation " + translationId + 
              ". Expected version " + expectedVersion + ", but found " + actualVersion);
    }
}
