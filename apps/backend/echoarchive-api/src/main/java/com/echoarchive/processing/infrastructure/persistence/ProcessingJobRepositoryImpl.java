package com.echoarchive.processing.infrastructure.persistence;

import com.echoarchive.processing.domain.model.ProcessingJob;
import com.echoarchive.processing.domain.model.ProcessingStatus;
import com.echoarchive.processing.domain.repository.ProcessingJobRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

/**
 * JPA repository implementation for processing jobs
 */
@Repository
public class ProcessingJobRepositoryImpl implements ProcessingJobRepository {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Override
    public Optional<ProcessingJob> findById(UUID id) {
        ProcessingJobEntity entity = entityManager.find(ProcessingJobEntity.class, id);
        return Optional.ofNullable(entity).map(this::toDomain);
    }
    
    @Override
    public List<ProcessingJob> findByOrganizationId(UUID organizationId) {
        TypedQuery<ProcessingJobEntity> query = entityManager.createQuery(
            "SELECT e FROM ProcessingJobEntity e WHERE e.organizationId = :organizationId", ProcessingJobEntity.class);
        query.setParameter("organizationId", organizationId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<ProcessingJob> findByMediaAssetId(UUID mediaAssetId) {
        TypedQuery<ProcessingJobEntity> query = entityManager.createQuery(
            "SELECT e FROM ProcessingJobEntity e WHERE e.mediaAssetId = :mediaAssetId", ProcessingJobEntity.class);
        query.setParameter("mediaAssetId", mediaAssetId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<ProcessingJob> findByStatus(ProcessingStatus status) {
        TypedQuery<ProcessingJobEntity> query = entityManager.createQuery(
            "SELECT e FROM ProcessingJobEntity e WHERE e.status = :status", ProcessingJobEntity.class);
        query.setParameter("status", status);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<ProcessingJob> findQueuedJobs(int limit) {
        TypedQuery<ProcessingJobEntity> query = entityManager.createQuery(
            "SELECT e FROM ProcessingJobEntity e WHERE e.status = :status ORDER BY e.priority ASC, e.createdAt ASC", 
            ProcessingJobEntity.class);
        query.setParameter("status", ProcessingStatus.QUEUED);
        query.setMaxResults(limit);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<ProcessingJob> findRunningJobs() {
        TypedQuery<ProcessingJobEntity> query = entityManager.createQuery(
            "SELECT e FROM ProcessingJobEntity e WHERE e.status = :status", ProcessingJobEntity.class);
        query.setParameter("status", ProcessingStatus.RUNNING);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<ProcessingJob> findExpiredJobs(Instant heartbeatThreshold) {
        TypedQuery<ProcessingJobEntity> query = entityManager.createQuery(
            "SELECT e FROM ProcessingJobEntity e WHERE e.status = :status AND e.startedAt < :threshold", ProcessingJobEntity.class);
        query.setParameter("status", ProcessingStatus.RUNNING);
        query.setParameter("threshold", heartbeatThreshold);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<ProcessingJob> findRetryableJobs(Instant nextRetryThreshold) {
        TypedQuery<ProcessingJobEntity> query = entityManager.createQuery(
            "SELECT e FROM ProcessingJobEntity e WHERE e.status = :status AND e.nextRetryAt <= :threshold", 
            ProcessingJobEntity.class);
        query.setParameter("status", ProcessingStatus.RETRY_WAIT);
        query.setParameter("threshold", nextRetryThreshold);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public ProcessingJob save(ProcessingJob job) {
        ProcessingJobEntity entity = toEntity(job);
        entityManager.persist(entity);
        return toDomain(entity);
    }
    
    @Override
    public void delete(ProcessingJob job) {
        ProcessingJobEntity entity = entityManager.find(ProcessingJobEntity.class, job.getId());
        if (entity != null) {
            entityManager.remove(entity);
        }
    }
    
    private ProcessingJob toDomain(ProcessingJobEntity entity) {
        return ProcessingJob.builder()
            .id(entity.getId())
            .organizationId(entity.getOrganizationId())
            .mediaAssetId(entity.getMediaAssetId())
            .processingType(com.echoarchive.processing.domain.model.ProcessingType.fromCode(entity.getProcessingType()))
            .processorVersion(entity.getProcessorVersion())
            .status(ProcessingStatus.valueOf(entity.getStatus().name()))
            .attemptCount(entity.getAttemptCount())
            .maxAttempts(entity.getMaxAttempts())
            .startedAt(entity.getStartedAt())
            .completedAt(entity.getCompletedAt())
            .nextRetryAt(entity.getNextRetryAt())
            .errorCode(entity.getErrorCode())
            .errorMessage(entity.getErrorMessage())
            .createdAt(entity.getCreatedAt())
            .updatedAt(entity.getUpdatedAt())
            .version(entity.getVersion())
            .build();
    }
    
    private ProcessingJobEntity toEntity(ProcessingJob job) {
        ProcessingJobEntity entity = new ProcessingJobEntity();
        entity.setId(job.getId());
        entity.setOrganizationId(job.getOrganizationId());
        entity.setMediaAssetId(job.getMediaAssetId());
        entity.setProcessingType(job.getProcessingType().getCode());
        entity.setProcessorVersion(job.getProcessorVersion());
        entity.setStatus(ProcessingJobEntity.ProcessingStatus.valueOf(job.getStatus().name()));
        entity.setAttemptCount(job.getAttemptCount());
        entity.setMaxAttempts(job.getMaxAttempts());
        entity.setStartedAt(job.getStartedAt());
        entity.setCompletedAt(job.getCompletedAt());
        entity.setNextRetryAt(job.getNextRetryAt());
        entity.setErrorCode(job.getErrorCode());
        entity.setErrorMessage(job.getErrorMessage());
        entity.setCreatedAt(job.getCreatedAt());
        entity.setUpdatedAt(job.getUpdatedAt());
        entity.setVersion(job.getVersion());
        return entity;
    }
}
