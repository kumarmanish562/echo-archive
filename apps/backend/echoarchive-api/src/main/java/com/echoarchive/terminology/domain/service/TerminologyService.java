package com.echoarchive.terminology.domain.service;

import com.echoarchive.terminology.domain.exception.TerminologyNotFoundException;
import com.echoarchive.terminology.domain.model.TerminologyEntry;
import com.echoarchive.terminology.domain.repository.TerminologyRepository;
import com.echoarchive.terminology.domain.repository.TerminologyVariantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Service for terminology management
 */
@Service
@Transactional
public class TerminologyService {
    
    private final TerminologyRepository terminologyRepository;
    private final TerminologyVariantRepository variantRepository;
    
    public TerminologyService(
        TerminologyRepository terminologyRepository,
        TerminologyVariantRepository variantRepository
    ) {
        this.terminologyRepository = terminologyRepository;
        this.variantRepository = variantRepository;
    }
    
    public TerminologyEntry createTerm(TerminologyEntry entry) {
        entry = TerminologyEntry.builder()
            .id(entry.getId())
            .organizationId(entry.getOrganizationId())
            .canonicalTerm(entry.getCanonicalTerm())
            .languageId(entry.getLanguageId())
            .dialectId(entry.getDialectId())
            .transliteration(entry.getTransliteration())
            .definition(entry.getDefinition())
            .culturalContext(entry.getCulturalContext())
            .usageNotes(entry.getUsageNotes())
            .status(TerminologyEntry.TerminologyStatus.DRAFT)
            .createdAt(Instant.now())
            .build();
        
        return terminologyRepository.save(entry);
    }
    
    public TerminologyEntry getTerm(UUID id) {
        return terminologyRepository.findById(id)
            .orElseThrow(() -> new TerminologyNotFoundException(id));
    }
    
    public List<TerminologyEntry> getTermsByOrganizationId(UUID organizationId) {
        return terminologyRepository.findByOrganizationId(organizationId);
    }
    
    public List<TerminologyEntry> getTermsByLanguageId(UUID languageId) {
        return terminologyRepository.findByLanguageId(languageId);
    }
    
    public List<TerminologyEntry> searchTerms(String searchTerm) {
        return terminologyRepository.searchByTerm(searchTerm);
    }
    
    public List<TerminologyEntry> getApprovedTerms() {
        return terminologyRepository.findApproved();
    }
    
    public TerminologyEntry updateTerm(UUID id, UUID userId, TerminologyEntry entry) {
        var existing = terminologyRepository.findById(id)
            .orElseThrow(() -> new TerminologyNotFoundException(id));
        
        if (!existing.getCreatedBy().equals(userId)) {
            throw new IllegalArgumentException("Only the creator can update this term");
        }
        
        var updated = TerminologyEntry.builder()
            .id(existing.getId())
            .organizationId(existing.getOrganizationId())
            .canonicalTerm(entry.getCanonicalTerm() != null ? entry.getCanonicalTerm() : existing.getCanonicalTerm())
            .languageId(entry.getLanguageId() != null ? entry.getLanguageId() : existing.getLanguageId())
            .dialectId(entry.getDialectId() != null ? entry.getDialectId() : existing.getDialectId())
            .transliteration(entry.getTransliteration() != null ? entry.getTransliteration() : existing.getTransliteration())
            .definition(entry.getDefinition() != null ? entry.getDefinition() : existing.getDefinition())
            .culturalContext(entry.getCulturalContext() != null ? entry.getCulturalContext() : existing.getCulturalContext())
            .usageNotes(entry.getUsageNotes() != null ? entry.getUsageNotes() : existing.getUsageNotes())
            .status(existing.getStatus())
            .createdAt(existing.getCreatedAt())
            .build();
        
        return terminologyRepository.save(updated);
    }
    
    public void deleteTerm(UUID id, UUID userId) {
        var existing = terminologyRepository.findById(id)
            .orElseThrow(() -> new TerminologyNotFoundException(id));
        
        if (!existing.getCreatedBy().equals(userId)) {
            throw new IllegalArgumentException("Only the creator can delete this term");
        }
        
        terminologyRepository.delete(existing);
    }
}
