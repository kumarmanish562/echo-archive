package com.echoarchive.evidence.domain.repository;

import com.echoarchive.evidence.domain.model.EvidenceAssessment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for evidence assessments
 */
public interface EvidenceAssessmentRepository {
    
    Optional<EvidenceAssessment> findById(UUID id);
    
    List<EvidenceAssessment> findByEvidenceId(UUID evidenceId);
    
    List<EvidenceAssessment> findByClaimId(UUID claimId);
    
    List<EvidenceAssessment> findByReviewerId(UUID reviewerId);
    
    EvidenceAssessment save(EvidenceAssessment assessment);
    
    void delete(EvidenceAssessment assessment);
}
