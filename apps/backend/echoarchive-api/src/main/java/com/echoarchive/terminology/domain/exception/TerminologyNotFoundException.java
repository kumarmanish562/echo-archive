package com.echoarchive.terminology.domain.exception;

/**
 * Exception thrown when terminology entry is not found
 */
public class TerminologyNotFoundException extends RuntimeException {
    public TerminologyNotFoundException(UUID id) {
        super("Terminology entry not found: " + id);
    }
}
