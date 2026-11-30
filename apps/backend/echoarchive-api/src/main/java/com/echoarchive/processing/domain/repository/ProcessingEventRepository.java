package com.echoarchive.processing.domain.repository;

import com.echoarchive.processing.domain.model.ProcessingEvent;
import com.echoarchive.processing.domain.model.ProcessingEvent.ProcessingEventType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for processing events
 */
public interface ProcessingEventRepository {
    
    Optional<ProcessingEvent> findById(UUID id);
    
    List<ProcessingEvent> findByJobId(UUID jobId);
    
    List<ProcessingEvent> findByEventType(ProcessingEventType eventType);
    
    List<ProcessingEvent> findRecentEvents(int limit);
    
    ProcessingEvent save(ProcessingEvent event);
}
