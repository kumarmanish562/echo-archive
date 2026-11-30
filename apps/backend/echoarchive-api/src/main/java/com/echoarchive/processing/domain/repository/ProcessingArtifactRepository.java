package com.echoarchive.processing.domain.repository;

import com.echoarchive.processing.domain.model.ProcessingArtifact;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for processing artifacts
 */
public interface ProcessingArtifactRepository {
    
    Optional<ProcessingArtifact> findById(UUID id);
    
    List<ProcessingArtifact> findByJobId(UUID jobId);
    
    List<ProcessingArtifact> findBySourceAssetId(UUID sourceAssetId);
    
    List<ProcessingArtifact> findByArtifactType(String artifactType);
    
    ProcessingArtifact save(ProcessingArtifact artifact);
    
    void delete(ProcessingArtifact artifact);
}
