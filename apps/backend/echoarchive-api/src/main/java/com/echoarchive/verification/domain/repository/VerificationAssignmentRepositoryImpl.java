package com.echoarchive.verification.infrastructure.persistence;

import com.echoarchive.verification.domain.model.VerificationAssignment;
import com.echoarchive.verification.domain.repository.VerificationAssignmentRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

/**
 * JPA repository implementation for verification assignments
 */
@Repository
public class VerificationAssignmentRepositoryImpl implements VerificationAssignmentRepository {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Override
    public Optional<VerificationAssignment> findById(UUID id) {
        VerificationAssignmentEntity entity = entityManager.find(VerificationAssignmentEntity.class, id);
        return Optional.ofNullable(entity).map(this::toDomain);
    }
    
    @Override
    public List<VerificationAssignment> findByVerificationCaseId(UUID verificationCaseId) {
        TypedQuery<VerificationAssignmentEntity> query = entityManager.createQuery(
            "SELECT e FROM VerificationAssignmentEntity e WHERE e.verificationCaseId = :verificationCaseId", VerificationAssignmentEntity.class);
        query.setParameter("verificationCaseId", verificationCaseId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<VerificationAssignment> findByReviewerId(UUID reviewerId) {
        TypedQuery<VerificationAssignmentEntity> query = entityManager.createQuery(
            "SELECT e FROM VerificationAssignmentEntity e WHERE e.reviewerId = :reviewerId", VerificationAssignmentEntity.class);
        query.setParameter("reviewerId", reviewerId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<VerificationAssignment> findAssignedToUser(UUID userId) {
        TypedQuery<VerificationAssignmentEntity> query = entityManager.createQuery(
            "SELECT e FROM VerificationAssignmentEntity e WHERE e.userId = :userId", VerificationAssignmentEntity.class);
        query.setParameter("userId", userId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public VerificationAssignment save(VerificationAssignment assignment) {
        VerificationAssignmentEntity entity = toEntity(assignment);
        entityManager.persist(entity);
        return toDomain(entity);
    }
    
    @Override
    public void delete(VerificationAssignment assignment) {
        VerificationAssignmentEntity entity = entityManager.find(VerificationAssignmentEntity.class, assignment.getId());
        if (entity != null) {
            entityManager.remove(entity);
        }
    }
    
    private VerificationAssignment toDomain(VerificationAssignmentEntity entity) {
        return VerificationAssignment.builder()
            .id(entity.getId())
            .verificationCaseId(entity.getVerificationCaseId())
            .reviewerId(entity.getReviewerId())
            .userId(entity.getUserId())
            .status(entity.getStatus())
            .assignedAt(entity.getAssignedAt())
            .dueDate(entity.getDueDate())
            .build();
    }
    
    private VerificationAssignmentEntity toEntity(VerificationAssignment assignment) {
        VerificationAssignmentEntity entity = new VerificationAssignmentEntity();
        entity.setId(assignment.getId());
        entity.setVerificationCaseId(assignment.getVerificationCaseId());
        entity.setReviewerId(assignment.getReviewerId());
        entity.setUserId(assignment.getUserId());
        entity.setStatus(assignment.getStatus());
        entity.setAssignedAt(assignment.getAssignedAt());
        entity.setDueDate(assignment.getDueDate());
        return entity;
    }
}
