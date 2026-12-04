package com.echoarchive.terminology.domain.exception;

import java.util.UUID;

/**
 * Exception thrown when terminology entry is not found
 */
public class TerminologyNotFoundException extends RuntimeException {
    public TerminologyNotFoundException(UUID id) {
        super("Terminology entry not found: " + id);
    }
}
