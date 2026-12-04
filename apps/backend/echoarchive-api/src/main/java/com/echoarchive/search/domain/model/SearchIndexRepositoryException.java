package com.echoarchive.search.domain.model;

public class SearchIndexRepositoryException extends RuntimeException {
    public SearchIndexRepositoryException(String message) {
        super(message);
    }

    public SearchIndexRepositoryException(String message, Throwable cause) {
        super(message, cause);
    }
}
