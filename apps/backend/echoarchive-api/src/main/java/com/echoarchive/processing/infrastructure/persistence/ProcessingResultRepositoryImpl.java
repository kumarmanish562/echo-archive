package com.echoarchive.processing.infrastructure.persistence;

import com.echoarchive.processing.domain.model.ProcessingResult;
import com.echoarchive.processing.domain.model.ProcessingResult.ProcessingResultStatus;
import com.echoarchive.processing.domain.repository.ProcessingResultRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

/**
 * JPA repository implementation for processing results
 */
@Repository
public class ProcessingResultRepositoryImpl implements ProcessingResultRepository {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Override
    public Optional<ProcessingResult> findById(UUID id) {
        ProcessingResultEntity entity = entityManager.find(ProcessingResultEntity.class, id);
        return Optional.ofNullable(entity).map(this::toDomain);
    }
    
    @Override
    public List<ProcessingResult> findByJobId(UUID jobId) {
        TypedQuery<ProcessingResultEntity> query = entityManager.createQuery(
            "SELECT e FROM ProcessingResultEntity e WHERE e.jobId = :jobId", ProcessingResultEntity.class);
        query.setParameter("jobId", jobId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<ProcessingResult> findByMediaAssetId(UUID mediaAssetId) {
        TypedQuery<ProcessingResultEntity> query = entityManager.createQuery(
            "SELECT e FROM ProcessingResultEntity e WHERE e.mediaAssetId = :mediaAssetId", ProcessingResultEntity.class);
        query.setParameter("mediaAssetId", mediaAssetId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<ProcessingResult> findByStatus(ProcessingResultStatus status) {
        TypedQuery<ProcessingResultEntity> query = entityManager.createQuery(
            "SELECT e FROM ProcessingResultEntity e WHERE e.status = :status", ProcessingResultEntity.class);
        query.setParameter("status", status);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<ProcessingResult> findReviewPendingResults() {
        TypedQuery<ProcessingResultEntity> query = entityManager.createQuery(
            "SELECT e FROM ProcessingResultEntity e WHERE e.status = :status", ProcessingResultEntity.class);
        query.setParameter("status", ProcessingResultStatus.REVIEW_PENDING);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public Optional<ProcessingResult> findLatestResultByJobId(UUID jobId) {
        TypedQuery<ProcessingResultEntity> query = entityManager.createQuery(
            "SELECT e FROM ProcessingResultEntity e WHERE e.jobId = :jobId ORDER BY e.createdAt DESC", ProcessingResultEntity.class);
        query.setParameter("jobId", jobId);
        query.setMaxResults(1);
        var result = query.getSingleResult();
        return Optional.ofNullable(result).map(this::toDomain);
    }
    
    @Override
    public ProcessingResult save(ProcessingResult result) {
        ProcessingResultEntity entity = toEntity(result);
        entityManager.persist(entity);
        return toDomain(entity);
    }
    
    @Override
    public void delete(ProcessingResult result) {
        ProcessingResultEntity entity = entityManager.find(ProcessingResultEntity.class, result.getId());
        if (entity != null) {
            entityManager.remove(entity);
        }
    }
    
    private ProcessingResult toDomain(ProcessingResultEntity entity) {
        return ProcessingResult.builder()
            .id(entity.getId())
            .jobId(entity.getJobId())
            .mediaAssetId(entity.getMediaAssetId())
            .resultType(entity.getResultType())
            .resultVersion(entity.getResultVersion())
            .status(ProcessingResultStatus.valueOf(entity.getStatus().name()))
            .contentJson(null)
            .textContent(entity.getTextContent())
            .metadata(null)
            .createdAt(entity.getCreatedAt())
            .build();
    }
    
    private ProcessingResultEntity toEntity(ProcessingResult result) {
        ProcessingResultEntity entity = new ProcessingResultEntity();
        entity.setId(result.getId());
        entity.setJobId(result.getJobId());
        entity.setMediaAssetId(result.getMediaAssetId());
        entity.setResultType(result.getResultType());
        entity.setResultVersion(result.getResultVersion());
        entity.setStatus(ProcessingResultEntity.ProcessingResultStatus.valueOf(result.getStatus().name()));
        entity.setContentJson(null);
        entity.setTextContent(result.getTextContent());
        entity.setMetadata(null);
        entity.setCreatedAt(result.getCreatedAt());
        return entity;
    }
}
