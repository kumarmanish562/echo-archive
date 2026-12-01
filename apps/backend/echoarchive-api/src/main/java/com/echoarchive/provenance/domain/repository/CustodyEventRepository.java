package com.echoarchive.provenance.domain.repository;

import com.echoarchive.provenance.domain.model.CustodyEvent;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for custody events
 */
public interface CustodyEventRepository {
    
    Optional<CustodyEvent> findById(UUID id);
    
    List<CustodyEvent> findByArchiveRecordId(UUID archiveRecordId);
    
    List<CustodyEvent> findByMediaAssetId(UUID mediaAssetId);
    
    List<CustodyEvent> findByOrganizationId(UUID organizationId);
    
    List<CustodyEvent> findByActorId(UUID actorId);
    
    List<CustodyEvent> findEventsBetween(Instant startDate, Instant endDate);
    
    Optional<CustodyEvent> findLatestEvent(UUID archiveRecordId);
    
    CustodyEvent save(CustodyEvent event);
    
    void delete(CustodyEvent event);
}
