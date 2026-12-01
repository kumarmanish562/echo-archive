package com.echoarchive.provenance.domain.repository;

import com.echoarchive.provenance.domain.model.ProvenanceParty;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for provenance parties
 */
public interface ProvenancePartyRepository {
    
    Optional<ProvenanceParty> findById(UUID id);
    
    List<ProvenanceParty> findByProvenanceRecordId(UUID provenanceRecordId);
    
    List<ProvenanceParty> findContributorsByRecordId(UUID archiveRecordId);
    
    List<ProvenanceParty> findReviewersByRecordId(UUID archiveRecordId);
    
    ProvenanceParty save(Participation participation);
    
    void delete(Participation participation);
}
