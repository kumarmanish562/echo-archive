package com.echoarchive.verification.domain.service;

import com.echoarchive.collection.domain.repository.AccessControlRepository;
import com.echoarchive.verification.domain.model.VerificationCase;
import com.echoarchive.verification.domain.model.VerificationReview;
import com.echoarchive.verification.domain.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Service for verification management
 */
@Service
@Transactional
public class VerificationService {
    
    private final VerificationCaseRepository caseRepository;
    private final VerificationReviewRepository reviewRepository;
    private final VerificationDecisionRepository decisionRepository;
    private final VerificationAssignmentRepository assignmentRepository;
    private final ReviewerExpertiseRepository expertiseRepository;
    private final AccessControlRepository accessControlRepository;
    
    public VerificationService(
        VerificationCaseRepository caseRepository,
        VerificationReviewRepository reviewRepository,
        VerificationDecisionRepository decisionRepository,
        VerificationAssignmentRepository assignmentRepository,
        ReviewerExpertiseRepository expertiseRepository,
        AccessControlRepository accessControlRepository
    ) {
        this.caseRepository = caseRepository;
        this.reviewRepository = reviewRepository;
        this.decisionRepository = decisionRepository;
        this.assignmentRepository = assignmentRepository;
        this.expertiseRepository = expertiseRepository;
        this.accessControlRepository = accessControlRepository;
    }
    
    public VerificationCase createVerificationCase(UUID userId, UUID organizationId, UUID archiveRecordId, UUID claimId) {
        if (!accessControlRepository.canUserCreateCollection(userId, organizationId)) {
            throw new AccessDeniedException("User does not have permission to create verification case for this organization");
        }
        
        VerificationCase caseEntity = VerificationCase.builder()
            .organizationId(organizationId)
            .archiveRecordId(archiveRecordId)
            .claimId(claimId)
            .status(VerificationCase.Status.SUBMITTED)
            .createdAt(Instant.now())
            .build();
        
        return caseRepository.save(caseEntity);
    }
    
    public VerificationCase assignReviewer(UUID userId, UUID caseId, UUID reviewerId) {
        VerificationCase caseEntity = caseRepository.findById(caseId)
            .orElseThrow(() -> new IllegalArgumentException("Verification case not found: " + caseId));
        
        if (!accessControlRepository.canUserManageReviewers(userId, caseEntity.getOrganizationId())) {
            throw new AccessDeniedException("User does not have permission to assign reviewers");
        }
        
        VerificationAssignment assignment = VerificationAssignment.builder()
            .verificationCaseId(caseId)
            .reviewerId(reviewerId)
            .assignedAt(Instant.now())
            .build();
        
        assignmentRepository.save(assignment);
        
        caseEntity = VerificationCase.builder()
            .id(caseEntity.getId())
            .organizationId(caseEntity.getOrganizationId())
            .archiveRecordId(caseEntity.getArchiveRecordId())
            .claimId(caseEntity.getClaimId())
            .status(VerificationCase.Status.UNDER_REVIEW)
            .assignedTo(reviewerId)
            .createdAt(caseEntity.getCreatedAt())
            .build();
        
        return caseRepository.save(caseEntity);
    }
    
    public VerificationCase submitReview(UUID userId, UUID caseId, VerificationReview review) {
        VerificationCase caseEntity = caseRepository.findById(caseId)
            .orElseThrow(() -> new IllegalArgumentException("Verification case not found: " + caseId));
        
        // Check if user is assigned reviewer
        if (!caseEntity.getAssignedTo().equals(userId)) {
            throw new AccessDeniedException("Only assigned reviewer can submit review");
        }
        
        review = VerificationReview.builder()
            .verificationCaseId(caseId)
            .reviewerId(userId)
            .assessment(review.getAssessment())
            .findings(review.getFindings())
            .confidenceScore(review.getConfidenceScore())
            .submittedAt(Instant.now())
            .build();
        
        reviewRepository.save(review);
        
        // Update case status based on review
        VerificationCase.Status newStatus = caseEntity.getStatus() == VerificationCase.Status.UNDER_REVIEW 
            ? VerificationCase.Status.REVIEW_COMPLETED 
            : caseEntity.getStatus();
        
        caseEntity = VerificationCase.builder()
            .id(caseEntity.getId())
            .organizationId(caseEntity.getOrganizationId())
            .archiveRecordId(caseEntity.getArchiveRecordId())
            .claimId(caseEntity.getClaimId())
            .status(newStatus)
            .assignedTo(caseEntity.getAssignedTo())
            .createdAt(caseEntity.getCreatedAt())
            .build();
        
        return caseRepository.save(caseEntity);
    }
    
    public VerificationCase recordDecision(UUID userId, UUID caseId, VerificationReview.Decision decision, String rationale) {
        VerificationCase caseEntity = caseRepository.findById(caseId)
            .orElseThrow(() -> new IllegalArgumentException("Verification case not found: " + caseId));
        
        // Check if user is a verifier or admin
        if (!accessControlRepository.canUserManageReviewers(userId, caseEntity.getOrganizationId())) {
            throw new AccessDeniedException("Only verifiers and admins can record decisions");
        }
        
        VerificationDecision decisionEntity = VerificationDecision.builder()
            .verificationCaseId(caseId)
            .decision(decision)
            .rationale(rationale)
            .recordedAt(Instant.now())
            .recordedBy(userId)
            .build();
        
        decisionRepository.save(decisionEntity);
        
        VerificationCase.Status newStatus = switch (decision) {
            case VERIFIED -> VerificationCase.Status.DECISION_RECORDED;
            case REJECTED -> VerificationCase.Status.DECISION_RECORDED;
            case NEEDS_MORE_EVIDENCE -> VerificationCase.Status.EVIDENCE_PENDING;
            case ON_HOLD -> VerificationCase.Status.ON_HOLD;
        };
        
        caseEntity = VerificationCase.builder()
            .id(caseEntity.getId())
            .organizationId(caseEntity.getOrganizationId())
            .archiveRecordId(caseEntity.getArchiveRecordId())
            .claimId(caseEntity.getClaimId())
            .status(newStatus)
            .assignedTo(caseEntity.getAssignedTo())
            .createdAt(caseEntity.getCreatedAt())
            .build();
        
        return caseRepository.save(caseEntity);
    }
    
    public VerificationCase getVerificationCase(UUID id) {
        return caseRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Verification case not found: " + id));
    }
    
    public List<VerificationCase> getVerificationCasesByRecordId(UUID recordId) {
        return caseRepository.findByArchiveRecordId(recordId);
    }
    
    public List<VerificationCase> getVerificationCasesByClaimId(UUID claimId) {
        return caseRepository.findByClaimId(claimId);
    }
    
    public List<VerificationCase> getCasesByStatus(VerificationCase.Status status) {
        return caseRepository.findByStatus(status);
    }
    
    public List<VerificationCase> getCasesAssignedToUser(UUID userId) {
        return caseRepository.findByAssignedTo(userId);
    }
    
    public VerificationReview submitReview(UUID userId, UUID caseId, VerificationReview review) {
        VerificationCase caseEntity = caseRepository.findById(caseId)
            .orElseThrow(() -> new IllegalArgumentException("Verification case not found: " + caseId));
        
        // Check if user is assigned reviewer
        if (!caseEntity.getAssignedTo().equals(userId)) {
            throw new AccessDeniedException("Only assigned reviewer can submit review");
        }
        
        review = VerificationReview.builder()
            .id(review.getId())
            .verificationCaseId(caseId)
            .reviewerId(userId)
            .assessment(review.getAssessment())
            .findings(review.getFindings())
            .confidenceScore(review.getConfidenceScore())
            .submittedAt(Instant.now())
            .build();
        
        return reviewRepository.save(review);
    }
    
    public List<VerificationReview> getReviewsForCase(UUID caseId) {
        return reviewRepository.findByVerificationCaseId(caseId);
    }
    
    public VerificationAssignment assignReviewer(UUID userId, UUID caseId, UUID reviewerId) {
        VerificationCase caseEntity = caseRepository.findById(caseId)
            .orElseThrow(() -> new IllegalArgumentException("Verification case not found: " + caseId));
        
        if (!accessControlRepository.canUserManageReviewers(userId, caseEntity.getOrganizationId())) {
            throw new AccessDeniedException("User does not have permission to assign reviewers");
        }
        
        VerificationAssignment assignment = VerificationAssignment.builder()
            .verificationCaseId(caseId)
            .reviewerId(reviewerId)
            .assignedAt(Instant.now())
            .build();
        
        return assignmentRepository.save(assignment);
    }
    
    public List<VerificationAssignment> getAssignmentsForCase(UUID caseId) {
        return assignmentRepository.findByVerificationCaseId(caseId);
    }
    
    public List<VerificationAssignment> getActiveAssignments() {
        return assignmentRepository.findActiveAssignments();
    }
}
