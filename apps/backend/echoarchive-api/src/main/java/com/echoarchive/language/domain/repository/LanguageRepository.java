package com.echoarchive.language.domain.repository;

import com.echoarchive.language.domain.model.Language;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for language management
 */
public interface LanguageRepository {
    
    Optional<Language> findById(UUID id);
    
    Optional<Language> findByCode(String code);
    
    List<Language> findAllActive();
    
    List<Language> findByFamily(String family);
    
    List<Language> searchByName(String searchTerm);
    
    Language save(Language language);
    
    void delete(Language language);
}
