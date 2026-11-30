package com.echoarchive.versioning.domain.repository;

import com.echoarchive.versioning.domain.model.ArchiveRecordVersion;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for archive record version management
 */
public interface ArchiveRecordVersionRepository {
    
    Optional<ArchiveRecordVersion> findById(UUID id);
    
    Optional<ArchiveRecordVersion> findByArchiveRecordIdAndVersionNumber(UUID archiveRecordId, int versionNumber);
    
    List<ArchiveRecordVersion> findByArchiveRecordId(UUID archiveRecordId);
    
    List<ArchiveRecordVersion> findRecentVersions(UUID archiveRecordId, int limit);
    
    ArchiveRecordVersion save(ArchiveRecordVersion version);
    
    void delete(ArchiveRecordVersion version);
}