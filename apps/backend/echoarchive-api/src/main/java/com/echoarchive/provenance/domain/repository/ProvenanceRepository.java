package com.echoarchive.provenance.domain.repository;

import com.echoarchive.provenance.domain.model.ProvenanceRecord;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for provenance management
 */
public interface ProvenanceRepository {
    
    Optional<ProvenanceRecord> findById(UUID id);
    
    List<ProvenanceRecord> findByArchiveRecordId(UUID archiveRecordId);
    
    List<ProvenanceRecord> findByMediaAssetId(UUID mediaAssetId);
    
    List<ProvenanceRecord> findByOrganizationId(UUID organizationId);
    
    List<ProvenanceRecord> findBySourceType(String sourceType);
    
    ProvenanceRecord save(ProvenanceRecord record);
    
    void delete(ProvenanceRecord record);
}
