package com.echoarchive.taxonomy.domain.repository;

import com.echoarchive.taxonomy.domain.model.HistoricalPeriod;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for historical period management
 */
public interface HistoricalPeriodRepository {
    
    Optional<HistoricalPeriod> findById(UUID id);
    Optional<HistoricalPeriod> findByName(String name);
    List<HistoricalPeriod> findAll();
    List<HistoricalPeriod> findByRegion(String region);
    HistoricalPeriod save(HistoricalPeriod period);
}