package com.echoarchive.processing.domain.repository;

import com.echoarchive.processing.domain.model.ProcessingResult;
import com.echoarchive.processing.domain.model.ProcessingResult.ProcessingResultStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for processing results
 */
public interface ProcessingResultRepository {
    
    Optional<ProcessingResult> findById(UUID id);
    
    List<ProcessingResult> findByJobId(UUID jobId);
    
    List<ProcessingResult> findByMediaAssetId(UUID mediaAssetId);
    
    List<ProcessingResult> findByStatus(ProcessingResultStatus status);
    
    List<ProcessingResult> findReviewPendingResults();
    
    Optional<ProcessingResult> findLatestResultByJobId(UUID jobId);
    
    ProcessingResult save(ProcessingResult result);
    
    void delete(ProcessingResult result);
}
