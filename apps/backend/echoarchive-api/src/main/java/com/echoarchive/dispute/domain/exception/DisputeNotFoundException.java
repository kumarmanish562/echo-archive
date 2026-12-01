package com.echoarchive.dispute.domain.exception;

import java.util.UUID;

/**
 * Exception thrown when a dispute cannot be found
 */
public class DisputeNotFoundException extends RuntimeException {
    
    public DisputeNotFoundException(UUID id) {
        super("Dispute not found: " + id);
    }
}
