package com.echoarchive.verification.infrastructure.persistence;

import com.echoarchive.verification.domain.model.VerificationReview;
import com.echoarchive.verification.domain.repository.VerificationReviewRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

/**
 * JPA repository implementation for verification reviews
 */
@Repository
public class VerificationReviewRepositoryImpl implements VerificationReviewRepository {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Override
    public Optional<VerificationReview> findById(UUID id) {
        VerificationReviewEntity entity = entityManager.find(VerificationReviewEntity.class, id);
        return Optional.ofNullable(entity).map(this::toDomain);
    }
    
    @Override
    public List<VerificationReview> findByVerificationCaseId(UUID verificationCaseId) {
        TypedQuery<VerificationReviewEntity> query = entityManager.createQuery(
            "SELECT e FROM VerificationReviewEntity e WHERE e.verificationCaseId = :verificationCaseId", VerificationReviewEntity.class);
        query.setParameter("verificationCaseId", verificationCaseId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<VerificationReview> findByClaimId(UUID claimId) {
        TypedQuery<VerificationReviewEntity> query = entityManager.createQuery(
            "SELECT e FROM VerificationReviewEntity e WHERE e.claimId = :claimId", VerificationReviewEntity.class);
        query.setParameter("claimId", claimId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<VerificationReview> findByReviewerId(UUID reviewerId) {
        TypedQuery<VerificationReviewEntity> query = entityManager.createQuery(
            "SELECT e FROM VerificationReviewEntity e WHERE e.reviewerId = :reviewerId", VerificationReviewEntity.class);
        query.setParameter("reviewerId", reviewerId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<VerificationReview> findPendingReviews() {
        TypedQuery<VerificationReviewEntity> query = entityManager.createQuery(
            "SELECT e FROM VerificationReviewEntity e WHERE e.status = :status", VerificationReviewEntity.class);
        query.setParameter("status", "PENDING");
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public VerificationReview save(VerificationReview review) {
        VerificationReviewEntity entity = toEntity(review);
        entityManager.persist(entity);
        return toDomain(entity);
    }
    
    @Override
    public void delete(VerificationReview review) {
        VerificationReviewEntity entity = entityManager.find(VerificationReviewEntity.class, review.getId());
        if (entity != null) {
            entityManager.remove(entity);
        }
    }
    
    private VerificationReview toDomain(VerificationReviewEntity entity) {
        return VerificationReview.builder()
            .id(entity.getId())
            .verificationCaseId(entity.getVerificationCaseId())
            .reviewerId(entity.getReviewerId())
            .assessment(entity.getAssessment() != null ? VerificationReview.Assessment.valueOf(entity.getAssessment()) : null)
            .findings(entity.getFindings())
            .confidenceScore(entity.getConfidenceScore())
            .submittedAt(entity.getSubmittedAt() != null ? entity.getSubmittedAt().toInstant(java.time.ZoneOffset.UTC) : null)
            .build();
    }
    
    private VerificationReviewEntity toEntity(VerificationReview review) {
        VerificationReviewEntity entity = new VerificationReviewEntity();
        entity.setId(review.getId());
        entity.setOrganizationId(UUID.randomUUID());
        entity.setVerificationCaseId(review.getVerificationCaseId());
        entity.setReviewerId(review.getReviewerId());
        entity.setAssessment(review.getAssessment() != null ? review.getAssessment().name() : null);
        entity.setFindings(review.getFindings());
        entity.setConfidenceScore(review.getConfidenceScore());
        entity.setSubmittedAt(review.getSubmittedAt() != null ? java.time.LocalDateTime.ofInstant(review.getSubmittedAt(), java.time.ZoneOffset.UTC) : java.time.LocalDateTime.now());
        return entity;
    }
}
