package com.echoarchive.processing.domain.model;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Registry for media processors
 */
public class ProcessorRegistry {
    
    private final List<MediaProcessor> processors;
    
    public ProcessorRegistry(List<MediaProcessor> processors) {
        this.processors = processors;
    }
    
    /**
     * Get processor for given media type and mime type
     */
    public MediaProcessor getProcessor(String mediaType, String mimeType) {
        return processors.stream()
            .filter(p -> p.supports(mediaType, mimeType))
            .findFirst()
            .orElseThrow(() -> new MediaProcessorException(
                "No processor available for media type: " + mediaType + ", mime type: " + mimeType,
                "UNSUPPORTED_MEDIA_TYPE"
            ));
    }
    
    /**
     * Get all processors that support a media type
     */
    public List<MediaProcessor> getProcessors(String mediaType) {
        return processors.stream()
            .filter(p -> p.supports(mediaType, null))
            .collect(Collectors.toList());
    }
    
    /**
     * Check if any processor supports the given media type
     */
    public boolean supports(String mediaType, String mimeType) {
        return processors.stream()
            .anyMatch(p -> p.supports(mediaType, mimeType));
    }
}
