package com.echoarchive.taxonomy.domain.repository;

import com.echoarchive.taxonomy.domain.model.Language;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for language management
 */
public interface LanguageRepository {
    
    Optional<Language> findById(UUID id);
    Optional<Language> findByCode(String code);
    List<Language> findAll();
    List<Language> findAllActive();
    List<Language> findByActive(boolean active);
    Language save(Language language);
}