package com.echoarchive.interoperability.infrastructure.security;

public class SsrfProtectionException extends SecurityException {
    public SsrfProtectionException(String message) {
        super(message);
    }
}
