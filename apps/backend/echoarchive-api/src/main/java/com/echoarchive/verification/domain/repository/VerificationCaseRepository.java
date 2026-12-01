package com.echoarchive.verification.domain.repository;

import com.echoarchive.verification.domain.model.VerificationCase;
import com.echoarchive.verification.domain.model.VerificationCase.Status;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for verification cases
 */
public interface VerificationCaseRepository {
    
    Optional<VerificationCase> findById(UUID id);
    
    List<VerificationCase> findByArchiveRecordId(UUID archiveRecordId);
    
    List<VerificationCase> findByClaimId(UUID claimId);
    
    List<VerificationCase> findByStatus(Status status);
    
    List<VerificationCase> findInReview();
    
    List<VerificationCase> findByOrganizationId(UUID organizationId);
    
    List<VerificationCase> findByAssignedTo(UUID assignedTo);
    
    VerificationCase save(VerificationCase caseEntity);
    
    void delete(VerificationCase caseEntity);
}
