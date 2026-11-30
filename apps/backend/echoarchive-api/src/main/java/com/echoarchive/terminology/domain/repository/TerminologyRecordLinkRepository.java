package com.echoarchive.terminology.domain.repository;

import com.echoarchive.terminology.domain.model.TerminologyRecordLink;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for terminology-record links
 */
public interface TerminologyRecordLinkRepository {
    
    Optional<TerminologyRecordLink> findById(UUID id);
    
    List<TerminologyRecordLink> findByTerminologyEntryId(UUID terminologyEntryId);
    
    List<TerminologyRecordLink> findByArchiveRecordId(UUID archiveRecordId);
    
    TerminologyRecordLink save(TerminologyRecordLink link);
    
    void delete(TerminologyRecordLink link);
}
