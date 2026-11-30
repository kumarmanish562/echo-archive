package com.echoarchive.processing.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for processing results
 */
@Entity
@Table(name = "processing_results", indexes = {
    @Index(name = "idx_processing_results_job", columnList = "job_id"),
    @Index(name = "idx_processing_results_asset", columnList = "media_asset_id"),
    @Index(name = "idx_processing_results_status", columnList = "status")
})
public class ProcessingResultEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    
    @Column(name = "job_id", nullable = false)
    private UUID jobId;
    
    @Column(name = "media_asset_id", nullable = false)
    private UUID mediaAssetId;
    
    @Column(name = "result_type", nullable = false)
    private String resultType;
    
    @Column(name = "result_version", nullable = false)
    private Integer resultVersion;
    
    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private ProcessingResultStatus status;
    
    @Column(name = "content_json", columnDefinition = "JSONB")
    private String contentJson;
    
    @Column(name = "text_content", columnDefinition = "TEXT")
    private String textContent;
    
    @Column(name = "metadata", columnDefinition = "JSONB")
    private String metadata;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    
    // Constructors
    public ProcessingResultEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getJobId() { return jobId; }
    public void setJobId(UUID jobId) { this.jobId = jobId; }
    
    public UUID getMediaAssetId() { return mediaAssetId; }
    public void setMediaAssetId(UUID mediaAssetId) { this.mediaAssetId = mediaAssetId; }
    
    public String getResultType() { return resultType; }
    public void setResultType(String resultType) { this.resultType = resultType; }
    
    public Integer getResultVersion() { return resultVersion; }
    public void setResultVersion(Integer resultVersion) { this.resultVersion = resultVersion; }
    
    public ProcessingResultStatus getStatus() { return status; }
    public void setStatus(ProcessingResultStatus status) { this.status = status; }
    
    public String getContentJson() { return contentJson; }
    public void setContentJson(String contentJson) { this.contentJson = contentJson; }
    
    public String getTextContent() { return textContent; }
    public void setTextContent(String textContent) { this.textContent = textContent; }
    
    public String getMetadata() { return metadata; }
    public void setMetadata(String metadata) { this.metadata = metadata; }
    
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    
    // Enums
    @Entity
    @Table(name = "processing_result_status")
    public static enum ProcessingResultStatus {
        REVIEW_PENDING, APPROVED, REJECTED
    }
}
