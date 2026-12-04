package com.echoarchive.processing.domain.repository;

import com.echoarchive.processing.domain.model.OutboxEvent;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Repository interface for outbox events
 */
public interface OutboxRepository {
    
    List<OutboxEvent> findUnpublishedEvents(int limit);
    
    List<OutboxEvent> findEventsToPublish(Instant before);
    
    OutboxEvent save(OutboxEvent event);
    
    void markPublished(UUID id);
    
    void deletePublishedEvents(Instant before);
}
