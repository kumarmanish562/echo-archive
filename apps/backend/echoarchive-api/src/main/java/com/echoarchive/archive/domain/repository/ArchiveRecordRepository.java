package com.echoarchive.archive.domain.repository;

import com.echoarchive.archive.domain.model.ArchiveRecord;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for archive record management
 */
public interface ArchiveRecordRepository {
    
    Optional<ArchiveRecord> findById(UUID id);
    
    Optional<ArchiveRecord> findBySlug(String slug);
    
    List<ArchiveRecord> findByOrganizationId(UUID organizationId);
    
    List<ArchiveRecord> findByCollectionId(UUID collectionId);
    
    List<ArchiveRecord> findByOrganizationIdAndStatus(UUID organizationId, ArchiveRecord.Status status);
    
    List<ArchiveRecord> findByCategory(UUID categoryId);
    
    List<ArchiveRecord> findByLanguage(UUID languageId);
    
    List<ArchiveRecord> findAccessibleRecords(UUID userId);
    
    List<ArchiveRecord> findRecordsByOrganizationAndVisibility(UUID organizationId, ArchiveRecord.Visibility visibility);
    
    ArchiveRecord save(ArchiveRecord record);
    
    void delete(ArchiveRecord record);
}