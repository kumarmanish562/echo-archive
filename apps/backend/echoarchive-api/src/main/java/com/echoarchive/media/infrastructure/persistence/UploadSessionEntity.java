package com.echoarchive.media.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for upload session
 */
@Entity
@Table(name = "upload_sessions", indexes = {
    @Index(name = "idx_session_organization", columnList = "organization_id"),
    @Index(name = "idx_session_uploaded_by", columnList = "uploaded_by_id"),
    @Index(name = "idx_session_status", columnList = "status"),
    @Index(name = "idx_session_session_key", columnList = "session_key")
})
public class UploadSessionEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    
    @Column(name = "uploaded_by_id", nullable = false)
    private UUID uploadedById;
    
    @Column(name = "session_key", nullable = false, unique = true)
    private String sessionKey;
    
    @Column(name = "original_filename", nullable = false)
    private String originalFilename;
    
    @Column(name = "content_type")
    private String contentType;
    
    @Column(name = "total_size_bytes", nullable = false)
    private long totalSizeBytes;
    
    @Column(name = "total_parts", nullable = false)
    private int totalParts;
    
    @Column(name = "completed_parts", nullable = false)
    private int completedParts;
    
    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private Status status;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
    
    @Column(name = "completed_at")
    private Instant completedAt;
    
    // Constructors
    public UploadSessionEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    
    public UUID getUploadedById() { return uploadedById; }
    public void setUploadedById(UUID uploadedById) { this.uploadedById = uploadedById; }
    
    public String getSessionKey() { return sessionKey; }
    public void setSessionKey(String sessionKey) { this.sessionKey = sessionKey; }
    
    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }
    
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    
    public long getTotalSizeBytes() { return totalSizeBytes; }
    public void setTotalSizeBytes(long totalSizeBytes) { this.totalSizeBytes = totalSizeBytes; }
    
    public int getTotalParts() { return totalParts; }
    public void setTotalParts(int totalParts) { this.totalParts = totalParts; }
    
    public int getCompletedParts() { return completedParts; }
    public void setCompletedParts(int completedParts) { this.completedParts = completedParts; }
    
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    
    // Enums
    public enum Status {
        INITIATED, PARTS_UPLOADED, COMPLETING, COMPLETED, ABORTED
    }
}
