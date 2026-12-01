package com.echoarchive.dispute.domain.repository;

import com.echoarchive.dispute.domain.model.DisputeResponse;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository implementation for dispute responses
 */
public class DisputeResponseRepositoryImpl implements DisputeResponseRepository {
    
    private final EntityManager entityManager;
    
    public DisputeResponseRepositoryImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }
    
    @Override
    public Optional<DisputeResponse> findById(UUID id) {
        DisputeResponse response = entityManager.find(DisputeResponse.class, id);
        return Optional.ofNullable(response);
    }
    
    @Override
    public List<DisputeResponse> findByDisputeId(UUID disputeId) {
        String jpql = "SELECT r FROM DisputeResponse r WHERE r.disputeId = :disputeId ORDER BY r.createdAt ASC";
        TypedQuery<DisputeResponse> query = entityManager.createQuery(jpql, DisputeResponse.class);
        query.setParameter("disputeId", disputeId);
        return query.getResultList();
    }
    
    @Override
    public List<DisputeResponse> findByUserId(UUID userId) {
        String jpql = "SELECT r FROM DisputeResponse r WHERE r.userId = :userId ORDER BY r.createdAt DESC";
        TypedQuery<DisputeResponse> query = entityManager.createQuery(jpql, DisputeResponse.class);
        query.setParameter("userId", userId);
        return query.getResultList();
    }
    
    @Override
    public DisputeResponse save(DisputeResponse response) {
        return entityManager.merge(response);
    }
    
    @Override
    public void delete(DisputeResponse response) {
        DisputeResponse managed = entityManager.find(DisputeResponse.class, response.getId());
        if (managed != null) {
            entityManager.remove(managed);
        }
    }
}
