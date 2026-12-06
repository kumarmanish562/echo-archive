package com.echoarchive.archive.domain.service;

import com.echoarchive.archive.domain.model.ArchiveRecord;
import com.echoarchive.archive.domain.repository.ArchiveRecordRepository;
import com.echoarchive.archive.domain.repository.TaxonomyRepository;
import com.echoarchive.collection.domain.repository.AccessControlRepository;
import com.echoarchive.collection.domain.service.CollectionService;
import com.echoarchive.versioning.domain.model.ArchiveRecordVersion;
import com.echoarchive.versioning.domain.repository.ArchiveRecordVersionRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Service for archive record management
 */
@Service
@Transactional
public class ArchiveRecordService {
    
    private final ArchiveRecordRepository archiveRecordRepository;
    private final ArchiveRecordVersionRepository versionRepository;
    private final AccessControlRepository accessControlRepository;
    private final TaxonomyRepository taxonomyRepository;
    private final CollectionService collectionService;
    
    public ArchiveRecordService(
        ArchiveRecordRepository archiveRecordRepository,
        ArchiveRecordVersionRepository versionRepository,
        AccessControlRepository accessControlRepository,
        TaxonomyRepository taxonomyRepository,
        CollectionService collectionService
    ) {
        this.archiveRecordRepository = archiveRecordRepository;
        this.versionRepository = versionRepository;
        this.accessControlRepository = accessControlRepository;
        this.taxonomyRepository = taxonomyRepository;
        this.collectionService = collectionService;
    }
    
    public ArchiveRecord createRecord(UUID userId, ArchiveRecord record) {
        // Validate collection ownership
        if (!record.getOrganizationId().equals(record.getCollectionId())) {
            // Check if user can access collection
            if (!accessControlRepository.canUserCreateCollection(userId, record.getOrganizationId())) {
                throw new AccessDeniedException("User does not have permission for this collection");
            }
        }
        
        // Validate category exists
        taxonomyRepository.findCategoryByCode("PHOTOGRAPH");
        
        // Validate language exists
        taxonomyRepository.findLanguageByCode("hi");
        
        // Set timestamps
        record = ArchiveRecord.builder()
            .id(record.getId())
            .organizationId(record.getOrganizationId())
            .collectionId(record.getCollectionId())
            .title(record.getTitle())
            .slug(record.getSlug())
            .description(record.getDescription())
            .categoryId(record.getCategoryId())
            .primaryLanguageId(record.getPrimaryLanguageId())
            .historicalPeriodId(record.getHistoricalPeriodId())
            .region(record.getRegion())
            .creator(record.getCreator())
            .contributorId(record.getContributorId())
            .visibility(record.getVisibility())
            .status(ArchiveRecord.Status.DRAFT)
            .createdById(userId)
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .versionNumber(1)
            .build();
        
        var savedRecord = archiveRecordRepository.save(record);
        
        // Create initial version
        createVersion(savedRecord, userId, "Initial record created");
        
        return savedRecord;
    }
    
    public ArchiveRecord updateRecord(UUID recordId, UUID userId, ArchiveRecord record) {
        var existing = archiveRecordRepository.findById(recordId)
            .orElseThrow(() -> new IllegalArgumentException("Record not found"));
        
        // Validate access - only edit own draft or have permission
        if (!existing.getCreatedById().equals(userId) && 
            !accessControlRepository.canUserArchiveCollection(userId, record.getCollectionId())) {
            throw new AccessDeniedException("User does not have permission to update this record");
        }
        
        // Create new version before update
        createVersion(existing, userId, "Record metadata updated");
        
        var updatedRecord = ArchiveRecord.builder()
            .id(existing.getId())
            .organizationId(existing.getOrganizationId())
            .collectionId(existing.getCollectionId())
            .title(record.getTitle() != null ? record.getTitle() : existing.getTitle())
            .slug(record.getSlug() != null ? record.getSlug() : existing.getSlug())
            .description(record.getDescription() != null ? record.getDescription() : existing.getDescription())
            .categoryId(record.getCategoryId() != null ? record.getCategoryId() : existing.getCategoryId())
            .primaryLanguageId(record.getPrimaryLanguageId() != null ? record.getPrimaryLanguageId() : existing.getPrimaryLanguageId())
            .historicalPeriodId(record.getHistoricalPeriodId() != null ? record.getHistoricalPeriodId() : existing.getHistoricalPeriodId())
            .region(record.getRegion() != null ? record.getRegion() : existing.getRegion())
            .creator(record.getCreator() != null ? record.getCreator() : existing.getCreator())
            .contributorId(record.getContributorId() != null ? record.getContributorId() : existing.getContributorId())
            .visibility(record.getVisibility() != null ? record.getVisibility() : existing.getVisibility())
            .status(existing.getStatus())
            .createdById(existing.getCreatedById())
            .updatedById(userId)
            .createdAt(existing.getCreatedAt())
            .updatedAt(Instant.now())
            .versionNumber(existing.getVersionNumber() + 1)
            .build();
        
        var savedRecord = archiveRecordRepository.save(updatedRecord);
        
        // Create new version after update
        createVersion(savedRecord, userId, "Record metadata updated");
        
        return savedRecord;
    }
    
    public ArchiveRecord submitRecord(UUID recordId, UUID userId) {
        var record = archiveRecordRepository.findById(recordId)
            .orElseThrow(() -> new IllegalArgumentException("Record not found"));
        
        if (!record.getCreatedById().equals(userId)) {
            throw new AccessDeniedException("Only the record creator can submit");
        }
        
        if (record.getStatus() != ArchiveRecord.Status.DRAFT) {
            throw new IllegalStateException("Record must be in DRAFT status to submit");
        }
        
        var submittedRecord = ArchiveRecord.builder()
            .id(record.getId())
            .organizationId(record.getOrganizationId())
            .collectionId(record.getCollectionId())
            .title(record.getTitle())
            .slug(record.getSlug())
            .description(record.getDescription())
            .categoryId(record.getCategoryId())
            .primaryLanguageId(record.getPrimaryLanguageId())
            .historicalPeriodId(record.getHistoricalPeriodId())
            .region(record.getRegion())
            .creator(record.getCreator())
            .contributorId(record.getContributorId())
            .visibility(record.getVisibility())
            .status(ArchiveRecord.Status.SUBMITTED)
            .createdById(record.getCreatedById())
            .updatedById(userId)
            .createdAt(record.getCreatedAt())
            .updatedAt(Instant.now())
            .versionNumber(record.getVersionNumber())
            .build();
        
        var savedRecord = archiveRecordRepository.save(submittedRecord);
        
        createVersion(savedRecord, userId, "Record submitted for review");
        
        return savedRecord;
    }
    
    public ArchiveRecord archiveRecord(UUID recordId, UUID userId) {
        var record = archiveRecordRepository.findById(recordId)
            .orElseThrow(() -> new IllegalArgumentException("Record not found"));
        
        if (!accessControlRepository.canUserArchiveCollection(userId, record.getCollectionId())) {
            throw new AccessDeniedException("User does not have permission to archive this record");
        }
        
        var archivedRecord = ArchiveRecord.builder()
            .id(record.getId())
            .organizationId(record.getOrganizationId())
            .collectionId(record.getCollectionId())
            .title(record.getTitle())
            .slug(record.getSlug())
            .description(record.getDescription())
            .categoryId(record.getCategoryId())
            .primaryLanguageId(record.getPrimaryLanguageId())
            .historicalPeriodId(record.getHistoricalPeriodId())
            .region(record.getRegion())
            .creator(record.getCreator())
            .contributorId(record.getContributorId())
            .visibility(record.getVisibility())
            .status(ArchiveRecord.Status.ARCHIVED)
            .createdById(record.getCreatedById())
            .updatedById(userId)
            .createdAt(record.getCreatedAt())
            .updatedAt(Instant.now())
            .versionNumber(record.getVersionNumber())
            .build();
        
        var savedRecord = archiveRecordRepository.save(archivedRecord);
        
        createVersion(savedRecord, userId, "Record archived");
        
        return savedRecord;
    }
    
    public ArchiveRecord getRecord(UUID recordId) {
        return archiveRecordRepository.findById(recordId)
            .orElseThrow(() -> new IllegalArgumentException("Record not found: " + recordId));
    }

    public ArchiveRecord restoreVersion(UUID recordId, int versionNumber, UUID userId) {
        var existing = getRecord(recordId);
        if (!accessControlRepository.canUserArchiveCollection(userId, existing.getCollectionId())) {
            throw new AccessDeniedException("User does not have permission to restore record version");
        }
        var version = getVersion(recordId, versionNumber);
        var snapshot = version.getSnapshot();
        var restored = ArchiveRecord.builder()
            .id(existing.getId())
            .organizationId(existing.getOrganizationId())
            .collectionId(existing.getCollectionId())
            .title(snapshot != null && snapshot.get("title") != null ? snapshot.get("title").toString() : existing.getTitle())
            .slug(existing.getSlug())
            .description(snapshot != null && snapshot.get("description") != null ? snapshot.get("description").toString() : existing.getDescription())
            .categoryId(existing.getCategoryId())
            .primaryLanguageId(existing.getPrimaryLanguageId())
            .historicalPeriodId(existing.getHistoricalPeriodId())
            .region(existing.getRegion())
            .creator(existing.getCreator())
            .contributorId(existing.getContributorId())
            .visibility(existing.getVisibility())
            .status(existing.getStatus())
            .createdById(existing.getCreatedById())
            .updatedById(userId)
            .createdAt(existing.getCreatedAt())
            .updatedAt(Instant.now())
            .versionNumber(existing.getVersionNumber() + 1)
            .build();
        var saved = archiveRecordRepository.save(restored);
        createVersion(saved, userId, "Restored from version " + versionNumber);
        return saved;
    }

    public List<ArchiveRecordVersion> getRecordVersions(UUID recordId) {
        return versionRepository.findByArchiveRecordId(recordId);
    }
    
    public ArchiveRecordVersion getVersion(UUID recordId, int versionNumber) {
        return versionRepository.findByArchiveRecordIdAndVersionNumber(recordId, versionNumber)
            .orElseThrow(() -> new IllegalArgumentException("Version not found"));
    }

    /**
     * Applies an approved Phase 11 community knowledge contribution by preserving the current
     * archive version snapshot (if not yet stored) and saving a new versioned record.
     */
    public ArchiveRecord applyApprovedCommunityContribution(
        UUID recordId,
        UUID reviewerId,
        String proposedTitle,
        String proposedDescription,
        String changeSummary
    ) {
        var existing = getRecord(recordId);
        if (versionRepository.findByArchiveRecordIdAndVersionNumber(recordId, existing.getVersionNumber()).isEmpty()) {
            createVersion(existing, existing.getUpdatedById() != null ? existing.getUpdatedById() : existing.getCreatedById(),
                "Baseline snapshot prior to approved community contribution");
        }
        var updated = ArchiveRecord.builder()
            .id(existing.getId())
            .organizationId(existing.getOrganizationId())
            .collectionId(existing.getCollectionId())
            .title(proposedTitle != null && !proposedTitle.isBlank() ? proposedTitle.trim() : existing.getTitle())
            .slug(existing.getSlug())
            .description(proposedDescription != null && !proposedDescription.isBlank() ? proposedDescription.trim() : existing.getDescription())
            .categoryId(existing.getCategoryId())
            .primaryLanguageId(existing.getPrimaryLanguageId())
            .historicalPeriodId(existing.getHistoricalPeriodId())
            .region(existing.getRegion())
            .creator(existing.getCreator())
            .contributorId(existing.getContributorId())
            .visibility(existing.getVisibility())
            .status(existing.getStatus())
            .createdById(existing.getCreatedById())
            .updatedById(reviewerId)
            .createdAt(existing.getCreatedAt())
            .updatedAt(Instant.now())
            .versionNumber(existing.getVersionNumber() + 1)
            .build();
        var saved = archiveRecordRepository.save(updated);
        createVersion(saved, reviewerId, changeSummary != null ? changeSummary : "Approved community knowledge contribution");
        return saved;
    }
    
    private void createVersion(ArchiveRecord record, UUID userId, String changeSummary) {
        Map<String, Object> snapshot = Map.of(
            "title", record.getTitle() != null ? record.getTitle() : "",
            "description", record.getDescription() != null ? record.getDescription() : "",
            "status", record.getStatus().name(),
            "visibility", record.getVisibility().name()
        );
        
        versionRepository.save(ArchiveRecordVersion.builder()
            .archiveRecordId(record.getId())
            .versionNumber(record.getVersionNumber())
            .snapshot(snapshot)
            .changeSummary(changeSummary)
            .changedById(userId)
            .createdAt(Instant.now())
            .build());
    }
}