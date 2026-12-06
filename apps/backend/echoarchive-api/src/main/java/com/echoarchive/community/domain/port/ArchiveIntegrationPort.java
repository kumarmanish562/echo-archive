package com.echoarchive.community.domain.port;

import java.util.UUID;

/**
 * Boundary adapter to existing archive and versioning application services.
 * Community services must never directly write to archive_records tables.
 */
public interface ArchiveIntegrationPort {

    record RecordMetadata(
        UUID id,
        UUID organizationId,
        UUID collectionId,
        String title,
        String description,
        String visibility,
        String status,
        int versionNumber
    ) {}

    RecordMetadata getRecordMetadata(UUID archiveRecordId);

    int applyApprovedContribution(
        UUID archiveRecordId,
        UUID reviewerId,
        String proposedTitle,
        String proposedDescription,
        String changeSummary
    );
}
