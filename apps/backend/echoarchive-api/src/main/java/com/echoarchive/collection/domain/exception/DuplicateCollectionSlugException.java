package com.echoarchive.collection.domain.exception;

/**
 * Exception thrown when a collection slug is already in use
 */
public class DuplicateCollectionSlugException extends RuntimeException {
    
    public DuplicateCollectionSlugException(String slug, String organization) {
        super("Collection slug '" + slug + "' already exists in organization: " + organization);
    }
}