package com.echoarchive.translation.domain.exception;

import java.util.UUID;

/**
 * Exception thrown when translation is not found
 */
public class TranslationNotFoundException extends RuntimeException {
    public TranslationNotFoundException(UUID id) {
        super("Translation not found: " + id);
    }
}
