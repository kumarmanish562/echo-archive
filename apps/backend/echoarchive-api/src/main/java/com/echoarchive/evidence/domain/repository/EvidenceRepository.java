package com.echoarchive.evidence.domain.repository;

import com.echoarchive.evidence.domain.model.Evidence;
import com.echoarchive.evidence.domain.model.Evidence.EvidenceStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for evidence management
 */
public interface EvidenceRepository {
    
    Optional<Evidence> findById(UUID id);
    
    List<Evidence> findByArchiveRecordId(UUID archiveRecordId);
    
    List<Evidence> findByClaimId(UUID claimId);
    
    List<Evidence> findByOrganizationId(UUID organizationId);
    
    List<Evidence> findByStatus(EvidenceStatus status);
    
    List<Evidence> findWithMediaAsset(UUID mediaAssetId);
    
    Evidence save(Evidence evidence);
    
    void delete(Evidence evidence);
}
