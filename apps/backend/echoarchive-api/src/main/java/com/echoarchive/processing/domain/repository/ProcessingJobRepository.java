package com.echoarchive.processing.domain.repository;

import com.echoarchive.processing.domain.model.ProcessingJob;
import com.echoarchive.processing.domain.model.ProcessingStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for processing job management
 */
public interface ProcessingJobRepository {
    
    Optional<ProcessingJob> findById(UUID id);
    
    List<ProcessingJob> findByOrganizationId(UUID organizationId);
    
    List<ProcessingJob> findByMediaAssetId(UUID mediaAssetId);
    
    List<ProcessingJob> findByStatus(ProcessingStatus status);
    
    List<ProcessingJob> findQueuedJobs(int limit);
    
    List<ProcessingJob> findRunningJobs();
    
    List<ProcessingJob> findExpiredJobs(Instant heartbeatThreshold);
    
    List<ProcessingJob> findRetryableJobs(Instant nextRetryThreshold);
    
    ProcessingJob save(ProcessingJob job);
    
    void delete(ProcessingJob job);
}
