package com.echoarchive.processing.domain.repository;

import com.echoarchive.processing.domain.model.ProcessedMessage;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for processed message tracking
 */
public interface ProcessedMessageRepository {
    
    Optional<ProcessedMessage> findByEventIdAndConsumerName(String eventId, String consumerName);
    
    List<ProcessedMessage> findRecentProcessedMessages(int limit);
    
    ProcessedMessage save(ProcessedMessage message);
    
    void delete(ProcessedMessage message);
}
