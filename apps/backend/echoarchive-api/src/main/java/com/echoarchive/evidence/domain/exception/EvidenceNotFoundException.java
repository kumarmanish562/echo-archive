package com.echoarchive.evidence.domain.exception;

/**
 * Exception thrown when evidence is not found
 */
public class EvidenceNotFoundException extends RuntimeException {
    public EvidenceNotFoundException(UUID id) {
        super("Evidence not found: " + id);
    }
}
