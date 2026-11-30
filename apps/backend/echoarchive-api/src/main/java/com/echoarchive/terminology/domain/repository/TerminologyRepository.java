package com.echoarchive.terminology.domain.repository;

import com.echoarchive.terminology.domain.model.TerminologyEntry;
import com.echoarchive.terminology.domain.model.TerminologyEntry.TerminologyStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for terminology management
 */
public interface TerminologyRepository {
    
    Optional<TerminologyEntry> findById(UUID id);
    
    List<TerminologyEntry> findByOrganizationId(UUID organizationId);
    
    List<TerminologyEntry> findByLanguageId(UUID languageId);
    
    List<TerminologyEntry> findByTerm(String term);
    
    List<TerminologyEntry> searchByTerm(String searchTerm);
    
    List<TerminologyEntry> findByStatus(TerminologyStatus status);
    
    List<TerminologyEntry> findApproved();
    
    TerminologyEntry save(TerminologyEntry entry);
    
    void delete(TerminologyEntry entry);
}
