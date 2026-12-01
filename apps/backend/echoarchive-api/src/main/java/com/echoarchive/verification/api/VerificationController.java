package com.echoarchive.verification.api;

import com.echoarchive.verification.domain.model.VerificationCase;
import com.echoarchive.verification.domain.model.VerificationReview;
import com.echoarchive.verification.domain.service.VerificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST API controller for verification management
 */
@RestController
@RequestMapping("/api/v1/verification")
public class VerificationController {
    
    private final VerificationService verificationService;
    
    public VerificationController(VerificationService verificationService) {
        this.verificationService = verificationService;
    }
    
    @PostMapping("/cases")
    public ResponseEntity<VerificationCase> createVerificationCase(
        @RequestParam UUID userId,
        @RequestParam UUID organizationId,
        @RequestParam UUID archiveRecordId,
        @RequestParam UUID claimId
    ) {
        VerificationCase caseEntity = verificationService.createVerificationCase(userId, organizationId, archiveRecordId, claimId);
        return ResponseEntity.ok(caseEntity);
    }
    
    @PostMapping("/cases/{caseId}/assign")
    public ResponseEntity<VerificationCase> assignReviewer(
        @RequestParam UUID userId,
        @PathVariable UUID caseId,
        @RequestParam UUID reviewerId
    ) {
        VerificationCase caseEntity = verificationService.assignReviewer(userId, caseId, reviewerId);
        return ResponseEntity.ok(caseEntity);
    }
    
    @PostMapping("/cases/{caseId}/reviews")
    public ResponseEntity<VerificationReview> submitReview(
        @RequestParam UUID userId,
        @PathVariable UUID caseId,
        @RequestBody VerificationReview review
    ) {
        VerificationReview reviewEntity = verificationService.submitReview(userId, caseId, review);
        return ResponseEntity.ok(reviewEntity);
    }
    
    @PostMapping("/cases/{caseId}/decisions")
    public ResponseEntity<VerificationCase> recordDecision(
        @RequestParam UUID userId,
        @PathVariable UUID caseId,
        @RequestBody DecisionRequest request
    ) {
        VerificationCase caseEntity = verificationService.recordDecision(userId, caseId, request.decision, request.rationale);
        return ResponseEntity.ok(caseEntity);
    }
    
    @GetMapping("/cases/{id}")
    public ResponseEntity<VerificationCase> getVerificationCase(@PathVariable UUID id) {
        VerificationCase caseEntity = verificationService.getVerificationCase(id);
        return ResponseEntity.ok(caseEntity);
    }
    
    @GetMapping("/cases/record/{recordId}")
    public ResponseEntity<List<VerificationCase>> getCasesByRecordId(@PathVariable UUID recordId) {
        List<VerificationCase> cases = verificationService.getVerificationCasesByRecordId(recordId);
        return ResponseEntity.ok(cases);
    }
    
    @GetMapping("/cases/claim/{claimId}")
    public ResponseEntity<List<VerificationCase>> getCasesByClaimId(@PathVariable UUID claimId) {
        List<VerificationCase> cases = verificationService.getVerificationCasesByClaimId(claimId);
        return ResponseEntity.ok(cases);
    }
    
    @GetMapping("/cases/status/{status}")
    public ResponseEntity<List<VerificationCase>> getCasesByStatus(@PathVariable String status) {
        VerificationCase.Status caseStatus = VerificationCase.Status.valueOf(status);
        List<VerificationCase> cases = verificationService.getCasesByStatus(caseStatus);
        return ResponseEntity.ok(cases);
    }
    
    @GetMapping("/cases/assigned/{userId}")
    public ResponseEntity<List<VerificationCase>> getCasesAssignedToUser(@PathVariable UUID userId) {
        List<VerificationCase> cases = verificationService.getCasesAssignedToUser(userId);
        return ResponseEntity.ok(cases);
    }
    
    @GetMapping("/reviews/{caseId}")
    public ResponseEntity<List<VerificationReview>> getReviewsForCase(@PathVariable UUID caseId) {
        List<VerificationReview> reviews = verificationService.getReviewsForCase(caseId);
        return ResponseEntity.ok(reviews);
    }
    
    // Request DTOs
    public static class DecisionRequest {
        public VerificationReview.Decision decision;
        public String rationale;
    }
}
