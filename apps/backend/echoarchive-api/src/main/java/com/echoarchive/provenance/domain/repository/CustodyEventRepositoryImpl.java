package com.echoarchive.provenance.infrastructure.persistence;

import com.echoarchive.provenance.domain.model.CustodyEvent;
import com.echoarchive.provenance.domain.repository.CustodyEventRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

/**
 * JPA repository implementation for custody events
 */
@Repository
public class CustodyEventRepositoryImpl implements CustodyEventRepository {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Override
    public Optional<CustodyEvent> findById(UUID id) {
        CustodyEventEntity entity = entityManager.find(CustodyEventEntity.class, id);
        return Optional.ofNullable(entity).map(this::toDomain);
    }
    
    @Override
    public List<CustodyEvent> findByArchiveRecordId(UUID archiveRecordId) {
        TypedQuery<CustodyEventEntity> query = entityManager.createQuery(
            "SELECT e FROM CustodyEventEntity e WHERE e.archiveRecordId = :archiveRecordId", CustodyEventEntity.class);
        query.setParameter("archiveRecordId", archiveRecordId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<CustodyEvent> findByMediaAssetId(UUID mediaAssetId) {
        TypedQuery<CustodyEventEntity> query = entityManager.createQuery(
            "SELECT e FROM CustodyEventEntity e WHERE e.mediaAssetId = :mediaAssetId", CustodyEventEntity.class);
        query.setParameter("mediaAssetId", mediaAssetId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<CustodyEvent> findByOrganizationId(UUID organizationId) {
        TypedQuery<CustodyEventEntity> query = entityManager.createQuery(
            "SELECT e FROM CustodyEventEntity e WHERE e.organizationId = :organizationId", CustodyEventEntity.class);
        query.setParameter("organizationId", organizationId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<CustodyEvent> findByActorId(UUID actorId) {
        TypedQuery<CustodyEventEntity> query = entityManager.createQuery(
            "SELECT e FROM CustodyEventEntity e WHERE e.actorId = :actorId", CustodyEventEntity.class);
        query.setParameter("actorId", actorId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<CustodyEvent> findEventsBetween(Instant startDate, Instant endDate) {
        TypedQuery<CustodyEventEntity> query = entityManager.createQuery(
            "SELECT e FROM CustodyEventEntity e WHERE e.occurredAt BETWEEN :startDate AND :endDate", CustodyEventEntity.class);
        query.setParameter("startDate", startDate);
        query.setParameter("endDate", endDate);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public Optional<CustodyEvent> findLatestEvent(UUID archiveRecordId) {
        TypedQuery<CustodyEventEntity> query = entityManager.createQuery(
            "SELECT e FROM CustodyEventEntity e WHERE e.archiveRecordId = :archiveRecordId ORDER BY e.occurredAt DESC", CustodyEventEntity.class);
        query.setParameter("archiveRecordId", archiveRecordId);
        query.setMaxResults(1);
        return Optional.ofNullable(query.getSingleResult()).map(this::toDomain);
    }
    
    @Override
    public CustodyEvent save(CustodyEvent event) {
        CustodyEventEntity entity = toEntity(event);
        entityManager.persist(entity);
        return toDomain(entity);
    }
    
    @Override
    public void delete(CustodyEvent event) {
        CustodyEventEntity entity = entityManager.find(CustodyEventEntity.class, event.getId());
        if (entity != null) {
            entityManager.remove(entity);
        }
    }
    
    private CustodyEvent toDomain(CustodyEventEntity entity) {
        return CustodyEvent.builder()
            .id(entity.getId())
            .organizationId(entity.getOrganizationId())
            .archiveRecordId(entity.getArchiveRecordId())
            .mediaAssetId(entity.getMediaAssetId())
            .eventType(entity.getEventType())
            .description(entity.getDescription())
            .actorId(entity.getActorId())
            .occurredAt(entity.getOccurredAt())
            .recordedAt(entity.getRecordedAt())
            .location(entity.getLocation())
            .sourceReference(entity.getSourceReference())
            .previousEventHash(entity.getPreviousEventHash())
            .eventHash(entity.getEventHash())
            .hashAlgorithm(entity.getHashAlgorithm())
            .canonicalizationVersion(entity.getCanonicalizationVersion())
            .createdAt(entity.getCreatedAt())
            .build();
    }
    
    private CustodyEventEntity toEntity(CustodyEvent event) {
        CustodyEventEntity entity = new CustodyEventEntity();
        entity.setId(event.getId());
        entity.setOrganizationId(event.getOrganizationId());
        entity.setArchiveRecordId(event.getArchiveRecordId());
        entity.setMediaAssetId(event.getMediaAssetId());
        entity.setEventType(event.getEventType());
        entity.setDescription(event.getDescription());
        entity.setActorId(event.getActorId());
        entity.setOccurredAt(event.getOccurredAt());
        entity.setRecordedAt(event.getRecordedAt());
        entity.setLocation(event.getLocation());
        entity.setSourceReference(event.getSourceReference());
        entity.setPreviousEventHash(event.getPreviousEventHash());
        entity.setEventHash(event.getEventHash());
        entity.setHashAlgorithm(event.getHashAlgorithm());
        entity.setCanonicalizationVersion(event.getCanonicalizationVersion());
        entity.setCreatedAt(event.getCreatedAt());
        return entity;
    }
}
