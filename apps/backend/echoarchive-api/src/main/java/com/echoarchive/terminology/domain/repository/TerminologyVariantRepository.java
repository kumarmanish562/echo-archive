package com.echoarchive.terminology.domain.repository;

import com.echoarchive.terminology.domain.model.TerminologyVariant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for terminology variants
 */
public interface TerminologyVariantRepository {
    
    Optional<TerminologyVariant> findById(UUID id);
    
    List<TerminologyVariant> findByTerminologyEntryId(UUID terminologyEntryId);
    
    List<TerminologyVariant> findByLanguageId(UUID languageId);
    
    Optional<TerminologyVariant> findByTerminologyEntryIdAndVariantText(UUID terminologyEntryId, String variantText);
    
    TerminologyVariant save(TerminologyVariant variant);
    
    void delete(TerminologyVariant variant);
}
