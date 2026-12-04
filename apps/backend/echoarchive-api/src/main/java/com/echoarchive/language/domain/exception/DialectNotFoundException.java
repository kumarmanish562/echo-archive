package com.echoarchive.language.domain.exception;

import java.util.UUID;

/**
 * Exception thrown when dialect is not found
 */
public class DialectNotFoundException extends RuntimeException {
    public DialectNotFoundException(UUID id) {
        super("Dialect not found: " + id);
    }

    public DialectNotFoundException(String name) {
        super("Dialect not found: " + name);
    }
}
