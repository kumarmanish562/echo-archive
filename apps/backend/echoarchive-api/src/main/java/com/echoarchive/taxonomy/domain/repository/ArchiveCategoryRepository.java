package com.echoarchive.taxonomy.domain.repository;

import com.echoarchive.taxonomy.domain.model.ArchiveCategory;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for archive category management
 */
public interface ArchiveCategoryRepository {
    
    Optional<ArchiveCategory> findById(UUID id);
    Optional<ArchiveCategory> findByCode(String code);
    List<ArchiveCategory> findAll();
    List<ArchiveCategory> findAllActive();
    List<ArchiveCategory> findByActive(boolean active);
    ArchiveCategory save(ArchiveCategory category);
}