package com.echoarchive.processing.domain.model;

import java.util.Map;

/**
 * Interface for media processors
 */
public interface MediaProcessor {
    
    /**
     * Check if this processor supports the given media type and mime type
     */
    boolean supports(
        String mediaType,
        String mimeType
    );
    
    /**
     * Process the media and return the result
     */
    ProcessingResult process(
        ProcessingContext context
    );
}
