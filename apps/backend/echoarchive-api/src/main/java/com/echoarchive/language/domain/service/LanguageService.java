package com.echoarchive.language.domain.service;

import com.echoarchive.language.domain.exception.DialectNotFoundException;
import com.echoarchive.language.domain.exception.LanguageCodeExistsException;
import com.echoarchive.language.domain.exception.LanguageNotFoundException;
import com.echoarchive.language.domain.exception.ScriptNotFoundException;
import com.echoarchive.language.domain.model.Dialect;
import com.echoarchive.language.domain.model.Language;
import com.echoarchive.language.domain.model.Script;
import com.echoarchive.language.domain.repository.DialectRepository;
import com.echoarchive.language.domain.repository.LanguageRepository;
import com.echoarchive.language.domain.repository.ScriptRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Service for language management
 */
@Service
@Transactional
public class LanguageService {
    
    private final LanguageRepository languageRepository;
    private final ScriptRepository scriptRepository;
    private final DialectRepository dialectRepository;
    
    public LanguageService(
        LanguageRepository languageRepository,
        ScriptRepository scriptRepository,
        DialectRepository dialectRepository
    ) {
        this.languageRepository = languageRepository;
        this.scriptRepository = scriptRepository;
        this.dialectRepository = dialectRepository;
    }
    
    public Language createLanguage(Language language) {
        // Check for duplicate code
        if (languageRepository.findByCode(language.getCode()).isPresent()) {
            throw new LanguageCodeExistsException(language.getCode());
        }
        
        language = Language.builder()
            .id(language.getId())
            .code(language.getCode())
            .name(language.getName())
            .nativeName(language.getNativeName())
            .family(language.getFamily())
            .active(language.isActive())
            .rightToLeft(language.isRightToLeft())
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .build();
        
        return languageRepository.save(language);
    }
    
    public Language getLanguage(UUID id) {
        return languageRepository.findById(id)
            .orElseThrow(() -> new LanguageNotFoundException(id));
    }
    
    public Language getLanguageByCode(String code) {
        return languageRepository.findByCode(code)
            .orElseThrow(() -> new LanguageNotFoundException(code));
    }
    
    public List<Language> getAllActiveLanguages() {
        return languageRepository.findAllActive();
    }
    
    public List<Language> searchLanguages(String searchTerm) {
        return languageRepository.searchByName(searchTerm);
    }
    
    public Script createScript(Script script) {
        script = Script.builder()
            .id(script.getId())
            .code(script.getCode())
            .name(script.getName())
            .unicodeScript(script.getUnicodeScript())
            .rightToLeft(script.isRightToLeft())
            .createdAt(Instant.now())
            .build();
        
        return scriptRepository.save(script);
    }
    
    public Script getScript(UUID id) {
        return scriptRepository.findById(id)
            .orElseThrow(() -> new ScriptNotFoundException(id));
    }
    
    public Script getScriptByCode(String code) {
        return scriptRepository.findByCode(code)
            .orElseThrow(() -> new ScriptNotFoundException(code));
    }
    
    public List<Script> getAllScripts() {
        return scriptRepository.findAll();
    }
    
    public Dialect createDialect(Dialect dialect) {
        // Verify language exists
        languageRepository.findById(dialect.getLanguageId())
            .orElseThrow(() -> new LanguageNotFoundException(dialect.getLanguageId()));
        
        dialect = Dialect.builder()
            .id(dialect.getId())
            .languageId(dialect.getLanguageId())
            .name(dialect.getName())
            .region(dialect.getRegion())
            .description(dialect.getDescription())
            .communityName(dialect.getCommunityName())
            .active(dialect.isActive())
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .build();
        
        return dialectRepository.save(dialect);
    }
    
    public Dialect getDialect(UUID id) {
        return dialectRepository.findById(id)
            .orElseThrow(() -> new DialectNotFoundException(id));
    }
    
    public List<Dialect> getDialectsByLanguageId(UUID languageId) {
        return dialectRepository.findByLanguageId(languageId);
    }
    
    public List<Dialect> getActiveDialectsByLanguageId(UUID languageId) {
        return dialectRepository.findActiveByLanguageId(languageId);
    }
}
