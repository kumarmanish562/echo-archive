package com.echoarchive.verification.domain.exception;

import java.util.UUID;

/**
 * Exception thrown when a verification case cannot be found
 */
public class VerificationCaseNotFoundException extends RuntimeException {
    
    public VerificationCaseNotFoundException(UUID id) {
        super("Verification case not found: " + id);
    }
}
