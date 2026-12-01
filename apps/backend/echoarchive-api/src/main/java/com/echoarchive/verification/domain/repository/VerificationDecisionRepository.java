package com.echoarchive.verification.domain.repository;

import com.echoarchive.verification.domain.model.VerificationDecision;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for verification decisions
 */
public interface VerificationDecisionRepository {
    
    Optional<VerificationDecision> findById(UUID id);
    
    List<VerificationDecision> findByVerificationCaseId(UUID verificationCaseId);
    
    List<VerificationDecision> findByClaimId(UUID claimId);
    
    List<VerificationDecision> findDecisionsByRecordId(UUID archiveRecordId);
    
    Optional<VerificationDecision> findLatestDecision(UUID claimId);
    
    VerificationDecision save(VerificationDecision decision);
    
    void delete(VerificationDecision decision);
}
