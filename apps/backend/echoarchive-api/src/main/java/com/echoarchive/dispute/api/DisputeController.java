package com.echoarchive.dispute.api;

import com.echoarchive.dispute.domain.model.DisputeResponse;
import com.echoarchive.dispute.domain.model.VerificationDispute;
import com.echoarchive.dispute.domain.service.DisputeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST API controller for dispute management
 */
@RestController
@RequestMapping("/api/v1/disputes")
public class DisputeController {
    
    private final DisputeService disputeService;
    
    public DisputeController(DisputeService disputeService) {
        this.disputeService = disputeService;
    }
    
    @PostMapping
    public ResponseEntity<VerificationDispute> createDispute(
        @RequestParam UUID userId,
        @RequestParam UUID organizationId,
        @RequestParam UUID verificationCaseId,
        @RequestParam UUID claimId,
        @RequestBody(required = false) DisputeRequest request
    ) {
        VerificationDispute dispute = VerificationDispute.builder()
            .claimId(claimId)
            .reason(request != null ? request.reason : null)
            .build();
        
        VerificationDispute created = disputeService.createDispute(userId, organizationId, verificationCaseId, dispute);
        return ResponseEntity.ok(created);
    }
    
    @PatchMapping("/{disputeId}/status")
    public ResponseEntity<VerificationDispute> updateDisputeStatus(
        @RequestParam UUID userId,
        @PathVariable UUID disputeId,
        @RequestBody StatusUpdateRequest request
    ) {
        VerificationDispute dispute = disputeService.updateDisputeStatus(userId, disputeId, request.status);
        return ResponseEntity.ok(dispute);
    }
    
    @PostMapping("/{disputeId}/responses")
    public ResponseEntity<DisputeResponse> addDisputeResponse(
        @RequestParam UUID userId,
        @PathVariable UUID disputeId,
        @RequestBody ResponseRequest request
    ) {
        DisputeResponse response = DisputeResponse.builder()
            .content(request.content)
            .type(request.type)
            .build();
        
        DisputeResponse created = disputeService.addDisputeResponse(userId, disputeId, response);
        return ResponseEntity.ok(created);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<VerificationDispute> getDispute(@PathVariable UUID id) {
        VerificationDispute dispute = disputeService.getDispute(id);
        return ResponseEntity.ok(dispute);
    }
    
    @GetMapping("/case/{verificationCaseId}")
    public ResponseEntity<List<VerificationDispute>> getDisputesByVerificationCaseId(@PathVariable UUID verificationCaseId) {
        List<VerificationDispute> disputes = disputeService.getDisputesByVerificationCaseId(verificationCaseId);
        return ResponseEntity.ok(disputes);
    }
    
    @GetMapping("/open")
    public ResponseEntity<List<VerificationDispute>> getOpenDisputes() {
        List<VerificationDispute> disputes = disputeService.getOpenDisputes();
        return ResponseEntity.ok(disputes);
    }
    
    @GetMapping("/{disputeId}/responses")
    public ResponseEntity<List<DisputeResponse>> getDisputeResponses(@PathVariable UUID disputeId) {
        List<DisputeResponse> responses = disputeService.getDisputeResponses(disputeId);
        return ResponseEntity.ok(responses);
    }
    
    @GetMapping("/user/{userId}/responses")
    public ResponseEntity<List<DisputeResponse>> getUserDisputeResponses(@PathVariable UUID userId) {
        List<DisputeResponse> responses = disputeService.getUserDisputeResponses(userId);
        return ResponseEntity.ok(responses);
    }
    
    // Request DTOs
    public static class DisputeRequest {
        public String reason;
    }
    
    public static class StatusUpdateRequest {
        public VerificationDispute.Status status;
    }
    
    public static class ResponseRequest {
        public String content;
        public DisputeResponse.ResponseType type;
    }
}
