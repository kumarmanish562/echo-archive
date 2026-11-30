package com.echoarchive.language.domain.repository;

import com.echoarchive.language.domain.model.Script;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for script management
 */
public interface ScriptRepository {
    
    Optional<Script> findById(UUID id);
    
    Optional<Script> findByCode(String code);
    
    List<Script> findAll();
    
    List<Script> findByRightToLeft(boolean rightToLeft);
    
    Script save(Script script);
    
    void delete(Script script);
}
