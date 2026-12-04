package com.echoarchive.versioning.domain.service;

import com.echoarchive.versioning.domain.model.ArchiveRecordVersion;
import com.echoarchive.versioning.domain.repository.ArchiveRecordVersionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Service for archive record versioning
 */
@Service
@Transactional
public class VersioningService {
    
    private final ArchiveRecordVersionRepository versionRepository;
    
    public VersioningService(ArchiveRecordVersionRepository versionRepository) {
        this.versionRepository = versionRepository;
    }
    
    public ArchiveRecordVersion createVersion(
        UUID archiveRecordId,
        int versionNumber,
        Map<String, Object> snapshot,
        String changeSummary,
        UUID changedById
    ) {
        var version = ArchiveRecordVersion.builder()
            .archiveRecordId(archiveRecordId)
            .versionNumber(versionNumber)
            .snapshot(snapshot)
            .changeSummary(changeSummary)
            .changedById(changedById)
            .createdAt(Instant.now())
            .build();
        
        return versionRepository.save(version);
    }
    
    public List<ArchiveRecordVersion> getRecordVersions(UUID archiveRecordId) {
        return versionRepository.findByArchiveRecordId(archiveRecordId);
    }
    
    public Optional<ArchiveRecordVersion> getVersion(UUID archiveRecordId, int versionNumber) {
        return versionRepository.findByArchiveRecordIdAndVersionNumber(archiveRecordId, versionNumber);
    }
    
    public ArchiveRecordVersion restoreVersion(
        UUID archiveRecordId,
        int versionNumber,
        UUID userId
    ) {
        var oldVersion = versionRepository.findByArchiveRecordIdAndVersionNumber(archiveRecordId, versionNumber)
            .orElseThrow(() -> new IllegalArgumentException("Version not found: " + versionNumber));
        
        // Create new version from restored data
        var newVersion = ArchiveRecordVersion.builder()
            .archiveRecordId(archiveRecordId)
            .versionNumber(versionNumber + 1)
            .snapshot(oldVersion.getSnapshot())
            .changeSummary("Restored from version " + versionNumber)
            .changedById(userId)
            .createdAt(Instant.now())
            .build();
        
        return versionRepository.save(newVersion);
    }
}