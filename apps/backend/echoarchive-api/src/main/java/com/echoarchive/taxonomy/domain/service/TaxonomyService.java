package com.echoarchive.taxonomy.domain.service;

import com.echoarchive.taxonomy.domain.model.*;
import com.echoarchive.taxonomy.domain.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Service for taxonomy management (categories, languages, historical periods)
 */
@Service
@Transactional
public class TaxonomyService {
    
    private final ArchiveCategoryRepository categoryRepository;
    private final LanguageRepository languageRepository;
    private final HistoricalPeriodRepository periodRepository;
    
    public TaxonomyService(
        ArchiveCategoryRepository categoryRepository,
        LanguageRepository languageRepository,
        HistoricalPeriodRepository periodRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.languageRepository = languageRepository;
        this.periodRepository = periodRepository;
    }
    
    public List<ArchiveCategory> getAllCategories() {
        return categoryRepository.findAllActive();
    }
    
    public Optional<ArchiveCategory> getCategoryByCode(String code) {
        return categoryRepository.findByCode(code);
    }
    
    public List<Language> getAllLanguages() {
        return languageRepository.findAllActive();
    }
    
    public Optional<Language> getLanguageByCode(String code) {
        return languageRepository.findByCode(code);
    }
    
    public List<HistoricalPeriod> getAllHistoricalPeriods() {
        return periodRepository.findAll();
    }
    
    public Optional<HistoricalPeriod> getHistoricalPeriodById(UUID id) {
        return periodRepository.findById(id);
    }
}