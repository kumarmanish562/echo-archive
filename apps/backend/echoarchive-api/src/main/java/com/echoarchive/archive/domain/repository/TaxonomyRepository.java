package com.echoarchive.archive.domain.repository;

import com.echoarchive.taxonomy.domain.model.ArchiveCategory;
import com.echoarchive.taxonomy.domain.model.HistoricalPeriod;
import com.echoarchive.taxonomy.domain.model.Language;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for taxonomy (categories, languages, historical periods)
 */
public interface TaxonomyRepository {
    
    // Category methods
    Optional<ArchiveCategory> findCategoryByCode(String code);
    List<ArchiveCategory> findAllActiveCategories();
    List<ArchiveCategory> findCategoriesByActive(boolean active);
    
    // Language methods
    Optional<Language> findLanguageByCode(String code);
    List<Language> findAllActiveLanguages();
    List<Language> findLanguagesByActive(boolean active);
    
    // Historical period methods
    Optional<HistoricalPeriod> findHistoricalPeriodById(UUID id);
    List<HistoricalPeriod> findAll();
    List<HistoricalPeriod> findHistoricalPeriodsByRegion(String region);
}