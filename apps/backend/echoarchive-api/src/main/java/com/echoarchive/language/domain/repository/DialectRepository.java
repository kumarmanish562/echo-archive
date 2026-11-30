package com.echoarchive.language.domain.repository;

import com.echoarchive.language.domain.model.Dialect;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for dialect management
 */
public interface DialectRepository {
    
    Optional<Dialect> findById(UUID id);
    
    List<Dialect> findByLanguageId(UUID languageId);
    
    List<Dialect> findByRegion(String region);
    
    List<Dialect> findByCommunityName(String communityName);
    
    List<Dialect> findActiveByLanguageId(UUID languageId);
    
    Dialect save(Dialect dialect);
    
    void delete(Dialect dialect);
}
