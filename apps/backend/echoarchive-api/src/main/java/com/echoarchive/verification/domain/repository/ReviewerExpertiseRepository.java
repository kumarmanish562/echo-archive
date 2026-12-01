package com.echoarchive.verification.domain.repository;

import com.echoarchive.verification.domain.model.ReviewerExpertise;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for reviewer expertise
 */
public interface ReviewerExpertiseRepository {
    
    Optional<ReviewerExpertise> findById(UUID id);
    
    Optional<ReviewerExpertise> findByUserId(UUID userId);
    
    List<ReviewerExpertise> findByLanguageId(UUID languageId);
    
    List<ReviewerExpertise> findActive();
    
    ReviewerExpertise save(ReviewerExpertise expertise);
    
    void delete(ReviewerExpertise expertise);
}
