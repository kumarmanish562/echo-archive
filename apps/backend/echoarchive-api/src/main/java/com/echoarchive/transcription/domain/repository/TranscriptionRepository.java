package com.echoarchive.transcription.domain.repository;

import com.echoarchive.transcription.domain.model.Transcription;
import com.echoarchive.transcription.domain.model.Transcription.TranscriptionStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for transcription management
 */
public interface TranscriptionRepository {
    
    Optional<Transcription> findById(UUID id);
    
    List<Transcription> findByArchiveRecordId(UUID archiveRecordId);
    
    List<Transcription> findByLanguageId(UUID languageId);
    
    List<Transcription> findByStatus(TranscriptionStatus status);
    
    List<Transcription> findDraftsForReview();
    
    List<Transcription> findApprovedByRecordId(UUID archiveRecordId);
    
    Transcription save(Transcription transcription);
    
    void delete(Transcription transcription);
}
