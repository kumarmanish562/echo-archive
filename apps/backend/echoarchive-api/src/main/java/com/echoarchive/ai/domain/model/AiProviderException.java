package com.echoarchive.ai.domain.model;

public class AiProviderException extends RuntimeException {
    private final String errorCode;
    private final boolean timeout;

    public AiProviderException(String errorCode, String message, boolean timeout) {
        super(message);
        this.errorCode = errorCode;
        this.timeout = timeout;
    }

    public AiProviderException(String errorCode, String message, boolean timeout, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.timeout = timeout;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public boolean isTimeout() {
        return timeout;
    }
}
