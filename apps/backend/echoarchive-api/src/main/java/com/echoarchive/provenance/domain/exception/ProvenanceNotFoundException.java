package com.echoarchive.provenance.domain.exception;

import java.util.UUID;

/**
 * Exception thrown when provenance record is not found
 */
public class ProvenanceNotFoundException extends RuntimeException {
    public ProvenanceNotFoundException(UUID id) {
        super("Provenance record not found: " + id);
    }
}
