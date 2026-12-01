package com.echoarchive.dispute.domain.service;

import com.echoarchive.dispute.domain.model.DisputeResponse;
import com.echoarchive.dispute.domain.model.VerificationDispute;
import com.echoarchive.dispute.domain.repository.DisputeResponseRepository;
import com.echoarchive.dispute.domain.repository.VerificationDisputeRepository;
import com.echoarchive.collection.domain.repository.AccessControlRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Service for dispute management
 */
@Service
@Transactional
public class DisputeService {
    
    private final VerificationDisputeRepository disputeRepository;
    private final DisputeResponseRepository responseRepository;
    private final AccessControlRepository accessControlRepository;
    
    public DisputeService(
        VerificationDisputeRepository disputeRepository,
        DisputeResponseRepository responseRepository,
        AccessControlRepository accessControlRepository
    ) {
        this.disputeRepository = disputeRepository;
        this.responseRepository = responseRepository;
        this.accessControlRepository = accessControlRepository;
    }
    
    public VerificationDispute createDispute(UUID userId, UUID organizationId, UUID verificationCaseId, VerificationDispute dispute) {
        if (!accessControlRepository.canUserCreateCollection(userId, organizationId)) {
            throw new AccessDeniedException("User does not have permission to create dispute for this organization");
        }
        
        dispute = VerificationDispute.builder()
            .id(dispute.getId())
            .verificationCaseId(verificationCaseId)
            .claimId(dispute.getClaimId())
            .dispute raiserId(userId)
            .status(VerificationDispute.Status.OPEN)
            .reason(dispute.getReason())
            .assignedTo(dispute.getAssignedTo())
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .build();
        
        return disputeRepository.save(dispute);
    }
    
    public VerificationDispute updateDisputeStatus(UUID userId, UUID disputeId, VerificationDispute.Status status) {
        VerificationDispute dispute = disputeRepository.findById(disputeId)
            .orElseThrow(() -> new IllegalArgumentException("Dispute not found: " + disputeId));
        
        dispute = VerificationDispute.builder()
            .id(dispute.getId())
            .verificationCaseId(dispute.getVerificationCaseId())
            .claimId(dispute.getClaimId())
            .dispute raiserId(dispute.getDispute raiserId())
            .status(status)
            .reason(dispute.getReason())
            .assignedTo(dispute.getAssignedTo())
            .createdAt(dispute.getCreatedAt())
            .updatedAt(Instant.now())
            .build();
        
        return disputeRepository.save(dispute);
    }
    
    public VerificationDispute getDispute(UUID id) {
        return disputeRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Dispute not found: " + id));
    }
    
    public List<VerificationDispute> getDisputesByVerificationCaseId(UUID verificationCaseId) {
        return disputeRepository.findByVerificationCaseId(verificationCaseId);
    }
    
    public List<VerificationDispute> getOpenDisputes() {
        return disputeRepository.findOpenDisputes();
    }
    
    public DisputeResponse addDisputeResponse(UUID userId, UUID disputeId, DisputeResponse response) {
        VerificationDispute dispute = disputeRepository.findById(disputeId)
            .orElseThrow(() -> new IllegalArgumentException("Dispute not found: " + disputeId));
        
        response = DisputeResponse.builder()
            .id(response.getId())
            .disputeId(disputeId)
            .userId(userId)
            .content(response.getContent())
            .type(response.getType())
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .build();
        
        return responseRepository.save(response);
    }
    
    public DisputeResponse getDisputeResponse(UUID id) {
        return responseRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Dispute response not found: " + id));
    }
    
    public List<DisputeResponse> getDisputeResponses(UUID disputeId) {
        return responseRepository.findByDisputeId(disputeId);
    }
    
    public List<DisputeResponse> getUserDisputeResponses(UUID userId) {
        return responseRepository.findByUserId(userId);
    }
}
