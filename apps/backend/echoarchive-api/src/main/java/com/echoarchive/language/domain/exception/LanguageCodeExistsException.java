package com.echoarchive.language.domain.exception;

/**
 * Exception thrown when language code already exists
 */
public class LanguageCodeExistsException extends RuntimeException {
    private final String code;

    public LanguageCodeExistsException(String code) {
        super("Language code already exists: " + code);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
