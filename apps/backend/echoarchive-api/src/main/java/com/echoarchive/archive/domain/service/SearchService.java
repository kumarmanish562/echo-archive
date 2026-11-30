package com.echoarchive.archive.domain.service;

import com.echoarchive.archive.domain.repository.ArchiveRecordRepository;
import com.echoarchive.archive.domain.model.ArchiveRecord;
import com.echoarchive.collection.domain.repository.AccessControlRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Service for searchable archive listings
 */
@Service
@Transactional
public class SearchService {
    
    private final ArchiveRecordRepository archiveRecordRepository;
    private final AccessControlRepository accessControlRepository;
    
    public SearchService(
        ArchiveRecordRepository archiveRecordRepository,
        AccessControlRepository accessControlRepository
    ) {
        this.archiveRecordRepository = archiveRecordRepository;
        this.accessControlRepository = accessControlRepository;
    }
    
    public List<ArchiveRecord> searchRecords(
        UUID userId,
        String query,
        UUID collectionId,
        UUID categoryId,
        String languageCode,
        UUID historicalPeriodId,
        ArchiveRecord.Status status,
        ArchiveRecord.Visibility visibility,
        int page,
        int size
    ) {
        // Get accessible collection IDs for user
        var accessibleCollectionIds = accessControlRepository.getAccessibleCollectionIds(userId);
        
        // Search with authorization filter
        return archiveRecordRepository.findAccessibleRecords(userId).stream()
            .filter(record -> query == null || 
                record.getTitle().toLowerCase().contains(query.toLowerCase()) ||
                (record.getDescription() != null && 
                 record.getDescription().toLowerCase().contains(query.toLowerCase())))
            .filter(record -> collectionId == null || record.getCollectionId().equals(collectionId))
            .filter(record -> categoryId == null || record.getCategoryId().equals(categoryId))
            .filter(record -> languageCode == null || 
                record.getPrimaryLanguageId().toString().equals(languageCode))
            .filter(record -> historicalPeriodId == null || 
                record.getHistoricalPeriodId().equals(historicalPeriodId))
            .filter(record -> status == null || record.getStatus().equals(status))
            .filter(record -> visibility == null || record.getVisibility().equals(visibility))
            .skip((long) page * size)
            .limit(size)
            .toList();
    }
    
    public long countSearchResults(
        UUID userId,
        String query,
        UUID collectionId,
        UUID categoryId,
        String languageCode,
        UUID historicalPeriodId,
        ArchiveRecord.Status status,
        ArchiveRecord.Visibility visibility
    ) {
        var accessibleRecords = archiveRecordRepository.findAccessibleRecords(userId);
        
        return accessibleRecords.stream()
            .filter(record -> query == null || 
                record.getTitle().toLowerCase().contains(query.toLowerCase()) ||
                (record.getDescription() != null && 
                 record.getDescription().toLowerCase().contains(query.toLowerCase())))
            .filter(record -> collectionId == null || record.getCollectionId().equals(collectionId))
            .filter(record -> categoryId == null || record.getCategoryId().equals(categoryId))
            .filter(record -> languageCode == null || 
                record.getPrimaryLanguageId().toString().equals(languageCode))
            .filter(record -> historicalPeriodId == null || 
                record.getHistoricalPeriodId().equals(historicalPeriodId))
            .filter(record -> status == null || record.getStatus().equals(status))
            .filter(record -> visibility == null || record.getVisibility().equals(visibility))
            .count();
    }
}