package com.echoarchive.language.domain.exception;

import java.util.UUID;

/**
 * Exception thrown when language is not found
 */
public class LanguageNotFoundException extends RuntimeException {
    public LanguageNotFoundException(UUID id) {
        super("Language not found: " + id);
    }

    public LanguageNotFoundException(String code) {
        super("Language not found: " + code);
    }
}
