package com.echoarchive.language.domain.repository;

import com.echoarchive.language.domain.model.RecordLanguage;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for record language metadata
 */
public interface RecordLanguageRepository {
    
    Optional<RecordLanguage> findById(UUID id);
    
    List<RecordLanguage> findByArchiveRecordId(UUID archiveRecordId);
    
    Optional<RecordLanguage> findByArchiveRecordIdAndIsOriginal(UUID archiveRecordId);
    
    List<RecordLanguage> findByLanguageId(UUID languageId);
    
    RecordLanguage save(RecordLanguage recordLanguage);
    
    void delete(RecordLanguage recordLanguage);
}
