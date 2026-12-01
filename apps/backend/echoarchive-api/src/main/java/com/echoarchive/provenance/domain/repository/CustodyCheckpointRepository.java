package com.echoarchive.provenance.domain.repository;

import com.echoarchive.provenance.domain.model.CustodyCheckpoint;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for custody checkpoints (digital integrity)
 */
public interface CustodyCheckpointRepository {
    
    Optional<CustodyCheckpoint> findById(UUID id);
    
    List<CustodyCheckpoint> findByMediaAssetId(UUID mediaAssetId);
    
    List<CustodyCheckpoint> findValidCheckpoints();
    
    Optional<CustodyCheckpoint> findLatestCheckpoint(UUID mediaAssetId);
    
    CustodyCheckpoint save(CustodyCheckpoint checkpoint);
    
    void delete(CustodyCheckpoint checkpoint);
}
