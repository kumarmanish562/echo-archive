package com.echoarchive.processing.api.dto;

import java.util.List;

/**
 * Request DTO for creating processing job
 */
public record CreateProcessingRequest(
    List<String> processingTypes,
    String priority
) {}
