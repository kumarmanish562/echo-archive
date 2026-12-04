package com.echoarchive.media.infrastructure.persistance;

import com.echoarchive.media.infrastructure.persistence.UploadSessionEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.echoarchive.media.domain.repository.UploadSessionRepository;
import com.echoarchive.media.domain.model.UploadSession;
import org.springframework.stereotype.Repository;

/**
 * JPA repository implementation for upload sessions
 */
@Repository
public class UploadSessionRepositoryImpl implements UploadSessionRepository {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Override
    public Optional<UploadSession> findById(UUID id) {
        UploadSessionEntity entity = entityManager.find(UploadSessionEntity.class, id);
        return Optional.ofNullable(entity).map(this::toDomain);
    }
    
    @Override
    public Optional<UploadSession> findBySessionKey(String sessionKey) {
        TypedQuery<UploadSessionEntity> query = entityManager.createQuery(
            "SELECT e FROM UploadSessionEntity e WHERE e.sessionKey = :sessionKey", UploadSessionEntity.class);
        query.setParameter("sessionKey", sessionKey);
        return Optional.ofNullable(query.getSingleResult()).map(this::toDomain);
    }
    
    @Override
    public List<UploadSession> findByOrganizationId(UUID organizationId) {
        TypedQuery<UploadSessionEntity> query = entityManager.createQuery(
            "SELECT e FROM UploadSessionEntity e WHERE e.organizationId = :organizationId", UploadSessionEntity.class);
        query.setParameter("organizationId", organizationId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<UploadSession> findByUploadedById(UUID userId) {
        TypedQuery<UploadSessionEntity> query = entityManager.createQuery(
            "SELECT e FROM UploadSessionEntity e WHERE e.uploadedById = :userId", UploadSessionEntity.class);
        query.setParameter("userId", userId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<UploadSession> findByStatus(UploadSession.Status status) {
        TypedQuery<UploadSessionEntity> query = entityManager.createQuery(
            "SELECT e FROM UploadSessionEntity e WHERE e.status = :status", UploadSessionEntity.class);
        query.setParameter("status", status);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<UploadSession> findExpiredSessions() {
        TypedQuery<UploadSessionEntity> query = entityManager.createQuery(
            "SELECT e FROM UploadSessionEntity e WHERE e.expiresAt < :now", UploadSessionEntity.class);
        query.setParameter("now", java.time.Instant.now());
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public UploadSession save(UploadSession session) {
        UploadSessionEntity entity = toEntity(session);
        entityManager.persist(entity);
        return toDomain(entity);
    }
    
    @Override
    public void delete(UploadSession session) {
        UploadSessionEntity entity = entityManager.find(UploadSessionEntity.class, session.getId());
        if (entity != null) {
            entityManager.remove(entity);
        }
    }
    
    private UploadSession toDomain(UploadSessionEntity entity) {
        return UploadSession.builder()
            .id(entity.getId())
            .organizationId(entity.getOrganizationId())
            .uploadedById(entity.getUploadedById())
            .sessionKey(entity.getSessionKey())
            .originalFilename(entity.getOriginalFilename())
            .contentType(entity.getContentType())
            .totalSizeBytes(entity.getTotalSizeBytes())
            .totalParts(entity.getTotalParts())
            .completedParts(entity.getCompletedParts())
            .status(UploadSession.Status.valueOf(entity.getStatus().name()))
            .createdAt(entity.getCreatedAt())
            .expiresAt(entity.getExpiresAt())
            .completedAt(entity.getCompletedAt())
            .build();
    }
    
    private UploadSessionEntity toEntity(UploadSession session) {
        UploadSessionEntity entity = new UploadSessionEntity();
        entity.setId(session.getId());
        entity.setOrganizationId(session.getOrganizationId());
        entity.setUploadedById(session.getUploadedById());
        entity.setSessionKey(session.getSessionKey());
        entity.setOriginalFilename(session.getOriginalFilename());
        entity.setContentType(session.getContentType());
        entity.setTotalSizeBytes(session.getTotalSizeBytes());
        entity.setTotalParts(session.getTotalParts());
        entity.setCompletedParts(session.getCompletedParts());
        entity.setStatus(UploadSessionEntity.Status.valueOf(session.getStatus().name()));
        entity.setCreatedAt(session.getCreatedAt());
        entity.setExpiresAt(session.getExpiresAt());
        entity.setCompletedAt(session.getCompletedAt());
        return entity;
    }
}
