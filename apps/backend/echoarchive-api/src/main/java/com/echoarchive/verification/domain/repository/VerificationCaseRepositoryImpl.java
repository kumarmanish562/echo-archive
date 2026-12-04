package com.echoarchive.verification.infrastructure.persistence;

import com.echoarchive.verification.domain.model.VerificationCase;
import com.echoarchive.verification.domain.model.VerificationCase.Status;
import com.echoarchive.verification.domain.repository.VerificationCaseRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

/**
 * JPA repository implementation for verification cases
 */
@Repository
public class VerificationCaseRepositoryImpl implements VerificationCaseRepository {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Override
    public Optional<VerificationCase> findById(UUID id) {
        VerificationCaseEntity entity = entityManager.find(VerificationCaseEntity.class, id);
        return Optional.ofNullable(entity).map(this::toDomain);
    }
    
    @Override
    public List<VerificationCase> findByArchiveRecordId(UUID archiveRecordId) {
        TypedQuery<VerificationCaseEntity> query = entityManager.createQuery(
            "SELECT e FROM VerificationCaseEntity e WHERE e.archiveRecordId = :archiveRecordId", VerificationCaseEntity.class);
        query.setParameter("archiveRecordId", archiveRecordId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<VerificationCase> findByClaimId(UUID claimId) {
        TypedQuery<VerificationCaseEntity> query = entityManager.createQuery(
            "SELECT e FROM VerificationCaseEntity e WHERE e.claimId = :claimId", VerificationCaseEntity.class);
        query.setParameter("claimId", claimId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<VerificationCase> findByStatus(Status status) {
        TypedQuery<VerificationCaseEntity> query = entityManager.createQuery(
            "SELECT e FROM VerificationCaseEntity e WHERE e.status = :status", VerificationCaseEntity.class);
        query.setParameter("status", status);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<VerificationCase> findInReview() {
        TypedQuery<VerificationCaseEntity> query = entityManager.createQuery(
            "SELECT e FROM VerificationCaseEntity e WHERE e.status IN :statuses", VerificationCaseEntity.class);
        query.setParameter("statuses", java.util.Arrays.asList(Status.UNDER_REVIEW, Status.ASSESSMENT_READY));
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<VerificationCase> findByOrganizationId(UUID organizationId) {
        TypedQuery<VerificationCaseEntity> query = entityManager.createQuery(
            "SELECT e FROM VerificationCaseEntity e WHERE e.organizationId = :organizationId", VerificationCaseEntity.class);
        query.setParameter("organizationId", organizationId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<VerificationCase> findByAssignedTo(UUID assignedTo) {
        TypedQuery<VerificationCaseEntity> query = entityManager.createQuery(
            "SELECT e FROM VerificationCaseEntity e WHERE e.assignedTo = :assignedTo", VerificationCaseEntity.class);
        query.setParameter("assignedTo", assignedTo);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public VerificationCase save(VerificationCase caseEntity) {
        VerificationCaseEntity entity = toEntity(caseEntity);
        entityManager.persist(entity);
        return toDomain(entity);
    }
    
    @Override
    public void delete(VerificationCase caseEntity) {
        VerificationCaseEntity entity = entityManager.find(VerificationCaseEntity.class, caseEntity.getId());
        if (entity != null) {
            entityManager.remove(entity);
        }
    }
    
    private VerificationCase toDomain(VerificationCaseEntity entity) {
        return VerificationCase.builder()
            .id(entity.getId())
            .organizationId(entity.getOrganizationId())
            .archiveRecordId(entity.getArchiveRecordId())
            .claimId(entity.getClaimId())
            .status(entity.getStatus() != null ? Status.valueOf(entity.getStatus()) : null)
            .assignedTo(entity.getAssignedTo())
            .createdAt(entity.getCreatedAt())
            .updatedAt(entity.getUpdatedAt())
            .build();
    }
    
    private VerificationCaseEntity toEntity(VerificationCase caseEntity) {
        VerificationCaseEntity entity = new VerificationCaseEntity();
        entity.setId(caseEntity.getId());
        entity.setOrganizationId(caseEntity.getOrganizationId());
        entity.setArchiveRecordId(caseEntity.getArchiveRecordId());
        entity.setClaimId(caseEntity.getClaimId());
        entity.setStatus(caseEntity.getStatus() != null ? caseEntity.getStatus().name() : null);
        entity.setAssignedTo(caseEntity.getAssignedTo());
        entity.setCreatedAt(caseEntity.getCreatedAt());
        entity.setUpdatedAt(caseEntity.getUpdatedAt());
        return entity;
    }
}
