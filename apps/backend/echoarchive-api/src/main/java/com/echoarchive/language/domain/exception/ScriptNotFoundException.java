package com.echoarchive.language.domain.exception;

import java.util.UUID;

/**
 * Exception thrown when script is not found
 */
public class ScriptNotFoundException extends RuntimeException {
    public ScriptNotFoundException(UUID id) {
        super("Script not found: " + id);
    }

    public ScriptNotFoundException(String code) {
        super("Script not found: " + code);
    }
}
