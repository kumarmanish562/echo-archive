package com.echoarchive.verification.domain.repository;

import com.echoarchive.verification.domain.model.VerificationReview;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for verification reviews
 */
public interface VerificationReviewRepository {
    
    Optional<VerificationReview> findById(UUID id);
    
    List<VerificationReview> findByVerificationCaseId(UUID verificationCaseId);
    
    List<VerificationReview> findByClaimId(UUID claimId);
    
    List<VerificationReview> findByReviewerId(UUID reviewerId);
    
    List<VerificationReview> findPendingReviews();
    
    VerificationReview save(VerificationReview review);
    
    void delete(VerificationReview review);
}
