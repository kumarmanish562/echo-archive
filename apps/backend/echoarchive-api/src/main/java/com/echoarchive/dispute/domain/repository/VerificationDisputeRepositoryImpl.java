package com.echoarchive.dispute.domain.repository;

import com.echoarchive.dispute.domain.model.VerificationDispute;
import com.echoarchive.dispute.domain.model.VerificationDispute.Status;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository implementation for verification disputes
 */
@Transactional
public class VerificationDisputeRepositoryImpl implements VerificationDisputeRepository {
    
    private final EntityManager entityManager;
    
    public VerificationDisputeRepositoryImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }
    
    @Override
    public Optional<VerificationDispute> findById(UUID id) {
        VerificationDispute dispute = entityManager.find(VerificationDispute.class, id);
        return Optional.ofNullable(dispute);
    }
    
    @Override
    public List<VerificationDispute> findByVerificationCaseId(UUID verificationCaseId) {
        String jpql = "SELECT d FROM VerificationDispute d WHERE d.verificationCaseId = :verificationCaseId ORDER BY d.createdAt DESC";
        TypedQuery<VerificationDispute> query = entityManager.createQuery(jpql, VerificationDispute.class);
        query.setParameter("verificationCaseId", verificationCaseId);
        return query.getResultList();
    }
    
    @Override
    public List<VerificationDispute> findByClaimId(UUID claimId) {
        String jpql = "SELECT d FROM VerificationDispute d WHERE d.claimId = :claimId ORDER BY d.createdAt DESC";
        TypedQuery<VerificationDispute> query = entityManager.createQuery(jpql, VerificationDispute.class);
        query.setParameter("claimId", claimId);
        return query.getResultList();
    }
    
    @Override
    public List<VerificationDispute> findByStatus(Status status) {
        String jpql = "SELECT d FROM VerificationDispute d WHERE d.status = :status ORDER BY d.createdAt DESC";
        TypedQuery<VerificationDispute> query = entityManager.createQuery(jpql, VerificationDispute.class);
        query.setParameter("status", status);
        return query.getResultList();
    }
    
    @Override
    public List<VerificationDispute> findOpenDisputes() {
        String jpql = "SELECT d FROM VerificationDispute d WHERE d.status IN :statuses ORDER BY d.createdAt DESC";
        TypedQuery<VerificationDispute> query = entityManager.createQuery(jpql, VerificationDispute.class);
        query.setParameter("statuses", List.of(Status.OPEN, Status.UNDER_REVIEW, Status.WAITING_RESPONSE));
        return query.getResultList();
    }
    
    @Override
    public VerificationDispute save(VerificationDispute dispute) {
        if (dispute.getCreatedAt() == null) {
            dispute = VerificationDispute.builder()
                .id(dispute.getId())
                .verificationCaseId(dispute.getVerificationCaseId())
                .claimId(dispute.getClaimId())
                .dispute raiserId(dispute.getDispute raiserId())
                .status(dispute.getStatus())
                .reason(dispute.getReason())
                .assignedTo(dispute.getAssignedTo())
                .createdAt(dispute.getCreatedAt())
                .updatedAt(dispute.getUpdatedAt())
                .build();
        }
        return entityManager.merge(dispute);
    }
    
    @Override
    public void delete(VerificationDispute dispute) {
        VerificationDispute managed = entityManager.find(VerificationDispute.class, dispute.getId());
        if (managed != null) {
            entityManager.remove(managed);
        }
    }
}
