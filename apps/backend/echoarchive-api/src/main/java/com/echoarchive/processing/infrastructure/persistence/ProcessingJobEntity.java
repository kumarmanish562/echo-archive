package com.echoarchive.processing.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for processing jobs
 */
@Entity
@Table(name = "processing_jobs", indexes = {
    @Index(name = "idx_processing_jobs_organization", columnList = "organization_id"),
    @Index(name = "idx_processing_jobs_media_asset", columnList = "media_asset_id"),
    @Index(name = "idx_processing_jobs_status", columnList = "status"),
    @Index(name = "idx_processing_jobs_priority", columnList = "priority"),
    @Index(name = "idx_processing_jobs_next_retry", columnList = "next_retry_at"),
    @Index(name = "idx_processing_jobs_created", columnList = "created_at")
})
public class ProcessingJobEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    
    @Column(name = "media_asset_id", nullable = false)
    private UUID mediaAssetId;
    
    @Column(name = "processing_type", nullable = false)
    private String processingType;
    
    @Column(name = "processor_version")
    private String processorVersion;
    
    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private ProcessingStatus status;
    
    @Column(name = "priority")
    private Integer priority;
    
    @Column(name = "attempt_count", nullable = false)
    private Integer attemptCount;
    
    @Column(name = "max_attempts", nullable = false)
    private Integer maxAttempts;
    
    @Column(name = "started_at")
    private Instant startedAt;
    
    @Column(name = "completed_at")
    private Instant completedAt;
    
    @Column(name = "next_retry_at")
    private Instant nextRetryAt;
    
    @Column(name = "error_code")
    private String errorCode;
    
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
    
    @Version
    @Column(name = "version", nullable = false)
    private Long version;
    
    // Constructors
    public ProcessingJobEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    
    public UUID getMediaAssetId() { return mediaAssetId; }
    public void setMediaAssetId(UUID mediaAssetId) { this.mediaAssetId = mediaAssetId; }
    
    public String getProcessingType() { return processingType; }
    public void setProcessingType(String processingType) { this.processingType = processingType; }
    
    public String getProcessorVersion() { return processorVersion; }
    public void setProcessorVersion(String processorVersion) { this.processorVersion = processorVersion; }
    
    public ProcessingStatus getStatus() { return status; }
    public void setStatus(ProcessingStatus status) { this.status = status; }
    
    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }
    
    public Integer getAttemptCount() { return attemptCount; }
    public void setAttemptCount(Integer attemptCount) { this.attemptCount = attemptCount; }
    
    public Integer getMaxAttempts() { return maxAttempts; }
    public void setMaxAttempts(Integer maxAttempts) { this.maxAttempts = maxAttempts; }
    
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    
    public Instant getNextRetryAt() { return nextRetryAt; }
    public void setNextRetryAt(Instant nextRetryAt) { this.nextRetryAt = nextRetryAt; }
    
    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
    
    // Enums
    @Entity
    @Table(name = "processing_status")
    public static enum ProcessingStatus {
        QUEUED, RUNNING, COMPLETED, FAILED, CANCELLED, RETRY_WAIT, REVIEW_PENDING, APPROVED, REJECTED
    }
}
