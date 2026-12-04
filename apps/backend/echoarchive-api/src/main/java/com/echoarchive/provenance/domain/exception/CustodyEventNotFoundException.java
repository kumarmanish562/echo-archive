package com.echoarchive.provenance.domain.exception;

import java.util.UUID;

/**
 * Exception thrown when custody event is not found
 */
public class CustodyEventNotFoundException extends RuntimeException {
    public CustodyEventNotFoundException(UUID id) {
        super("Custody event not found: " + id);
    }
}
