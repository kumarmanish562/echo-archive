package com.echoarchive.collection.domain.exception;

import java.util.UUID;

/**
 * Exception thrown when a collection is not found
 */
public class CollectionNotFoundException extends RuntimeException {
    
    public CollectionNotFoundException(UUID id) {
        super("Collection not found: " + id);
    }
    
    public CollectionNotFoundException(String slug) {
        super("Collection not found: " + slug);
    }
}