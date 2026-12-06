package com.echoarchive.community.infrastructure.persistence;

import com.echoarchive.archive.domain.service.ArchiveRecordService;
import com.echoarchive.community.domain.port.ArchiveIntegrationPort;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ArchiveModuleIntegrationAdapter implements ArchiveIntegrationPort {

    private final ArchiveRecordService archiveRecordService;

    public ArchiveModuleIntegrationAdapter(ArchiveRecordService archiveRecordService) {
        this.archiveRecordService = archiveRecordService;
    }

    @Override
    public RecordMetadata getRecordMetadata(UUID archiveRecordId) {
        var rec = archiveRecordService.getRecord(archiveRecordId);
        return new RecordMetadata(
            rec.getId(),
            rec.getOrganizationId(),
            rec.getCollectionId(),
            rec.getTitle(),
            rec.getDescription(),
            rec.getVisibility().name(),
            rec.getStatus().name(),
            rec.getVersionNumber()
        );
    }

    @Override
    public int applyApprovedContribution(
        UUID archiveRecordId,
        UUID reviewerId,
        String proposedTitle,
        String proposedDescription,
        String changeSummary
    ) {
        var updated = archiveRecordService.applyApprovedCommunityContribution(
            archiveRecordId, reviewerId, proposedTitle, proposedDescription, changeSummary
        );
        return updated.getVersionNumber();
    }
}
