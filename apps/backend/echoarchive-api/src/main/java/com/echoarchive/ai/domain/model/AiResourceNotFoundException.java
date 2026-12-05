package com.echoarchive.ai.domain.model;

public class AiResourceNotFoundException extends RuntimeException {
    public AiResourceNotFoundException(String message) {
        super(message);
    }
}
