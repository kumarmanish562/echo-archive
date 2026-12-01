package com.echoarchive.provenance.domain.repository;

import com.echoarchive.provenance.domain.model.ProvenanceRelationship;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for provenance relationships
 */
public interface ProvenanceRelationshipRepository {
    
    Optional<ProvenanceRelationship> findById(UUID id);
    
    List<ProvenanceRelationship> findByProvenanceRecordId(UUID provenanceRecordId);
    
    List<ProvenanceRelationship> findContributionsByRecordId(UUID archiveRecordId);
    
    List<ProvenanceRelationship> findContributionsByPartyId(UUID partyId);
    
    ProvenanceRelationship save(ProvenanceRelationship relationship);
    
    void delete(ProvenanceRelationship relationship);
}
