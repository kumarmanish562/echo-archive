package com.echoarchive.verification.domain.repository;

import com.echoarchive.verification.domain.model.VerificationAssignment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for verification assignments
 */
public interface VerificationAssignmentRepository {
    
    Optional<VerificationAssignment> findById(UUID id);
    
    List<VerificationAssignment> findByVerificationCaseId(UUID verificationCaseId);
    
    List<VerificationAssignment> findByReviewerId(UUID reviewerId);
    
    List<VerificationAssignment> findAssignedToUser(UUID userId);
    
    VerificationAssignment save(VerificationAssignment assignment);
    
    void delete(VerificationAssignment assignment);
}
