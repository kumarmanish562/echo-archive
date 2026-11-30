package com.echoarchive.collection.domain.repository;

import com.echoarchive.collection.domain.model.CollectionStatistics;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for collection statistics
 */
public interface CollectionStatisticsRepository {
    
    Optional<CollectionStatistics> getStatistics(UUID collectionId);
}