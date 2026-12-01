package com.echoarchive.verification.domain.exception;

import java.util.UUID;

/**
 * Exception thrown when a verification review cannot be found
 */
public class VerificationReviewNotFoundException extends RuntimeException {
    
    public VerificationReviewNotFoundException(UUID id) {
        super("Verification review not found: " + id);
    }
}
