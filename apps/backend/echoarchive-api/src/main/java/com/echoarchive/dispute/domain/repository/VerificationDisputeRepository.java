package com.echoarchive.dispute.domain.repository;

import com.echoarchive.dispute.domain.model.VerificationDispute;
import com.echoarchive.dispute.domain.model.VerificationDispute.Status;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for verification disputes
 */
public interface VerificationDisputeRepository {
    
    Optional<VerificationDispute> findById(UUID id);
    
    List<VerificationDispute> findByVerificationCaseId(UUID verificationCaseId);
    
    List<VerificationDispute> findByClaimId(UUID claimId);
    
    List<VerificationDispute> findByStatus(Status status);
    
    List<VerificationDispute> findOpenDisputes();
    
    VerificationDispute save(VerificationDispute dispute);
    
    void delete(VerificationDispute dispute);
}
