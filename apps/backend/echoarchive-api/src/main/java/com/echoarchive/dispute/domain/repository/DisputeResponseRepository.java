package com.echoarchive.dispute.domain.repository;

import com.echoarchive.dispute.domain.model.DisputeResponse;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for dispute responses
 */
public interface DisputeResponseRepository {
    
    Optional<DisputeResponse> findById(UUID id);
    
    List<DisputeResponse> findByDisputeId(UUID disputeId);
    
    List<DisputeResponse> findByUserId(UUID userId);
    
    DisputeResponse save(DisputeResponse response);
    
    void delete(DisputeResponse response);
}
