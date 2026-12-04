package com.echoarchive.evidence.domain.exception;

import java.util.UUID;

/**
 * Exception thrown when evidence is not found
 */
public class EvidenceNotFoundException extends RuntimeException {
    public EvidenceNotFoundException(UUID id) {
        super("Evidence not found: " + id);
    }
}
