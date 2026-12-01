package com.echoarchive.verification.domain.exception;

import java.util.UUID;

/**
 * Exception thrown when a reviewer assignment cannot be found
 */
public class ReviewerAssignmentNotFoundException extends RuntimeException {
    
    public ReviewerAssignmentNotFoundException(UUID id) {
        super("Reviewer assignment not found: " + id);
    }
}
