package com.echoarchive.translation.domain.repository;

import com.echoarchive.translation.domain.model.TranslationReview;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for translation reviews
 */
public interface TranslationReviewRepository {
    
    Optional<TranslationReview> findById(UUID id);
    
    List<TranslationReview> findByTranslationId(UUID translationId);
    
    List<TranslationReview> findByReviewedById(UUID reviewedById);
    
    TranslationReview save(TranslationReview review);
    
    void delete(TranslationReview review);
}
