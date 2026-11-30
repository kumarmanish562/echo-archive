package com.echoarchive.translation.domain.repository;

import com.echoarchive.translation.domain.model.Translation;
import com.echoarchive.translation.domain.model.Translation.TranslationStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for translation management
 */
public interface TranslationRepository {
    
    Optional<Translation> findById(UUID id);
    
    List<Translation> findBySourceTranscriptionId(UUID sourceTranscriptionId);
    
    List<Translation> findBySourceTranslationId(UUID sourceTranslationId);
    
    List<Translation> findByTargetLanguageId(UUID targetLanguageId);
    
    List<Translation> findByStatus(TranslationStatus status);
    
    List<Translation> findApprovedByRecordId(UUID archiveRecordId);
    
    Optional<Translation> findLatestApproved(UUID sourceTranscriptionId, UUID targetLanguageId);
    
    Translation save(Translation translation);
    
    void delete(Translation translation);
}
