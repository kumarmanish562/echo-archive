package com.echoarchive.processing.domain.model;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Service for processing result management
 */
public interface ProcessingResultService {
    
    /**
     * Create a new processing result
     */
    ProcessingResult createResult(
        UUID jobId,
        UUID mediaAssetId,
        String resultType,
        Map<String, Object> contentJson,
        String textContent,
        Map<String, Object> metadata
    );
    
    /**
     * Get result by ID
     */
    ProcessingResult getResult(UUID resultId);
    
    /**
     * Get results by job ID
     */
    List<ProcessingResult> getResultsByJobId(UUID jobId);
    
    /**
     * Get latest result for a job
     */
    ProcessingResult getLatestResult(UUID jobId);
    
    /**
     * Review a result
     */
    ProcessingResult reviewResult(
        UUID resultId,
        UUID reviewerId,
        ProcessingResult.ProcessingResultStatus status,
        String reviewComment
    );
}
