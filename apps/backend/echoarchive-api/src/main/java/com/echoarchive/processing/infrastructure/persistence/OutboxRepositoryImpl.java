package com.echoarchive.processing.infrastructure.persistence;

import com.echoarchive.processing.domain.model.OutboxEvent;
import com.echoarchive.processing.domain.repository.OutboxRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * JPA repository implementation for outbox events
 */
@Repository
@Transactional
public class OutboxRepositoryImpl implements OutboxRepository {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Override
    public List<OutboxEvent> findUnpublishedEvents(int limit) {
        TypedQuery<OutboxEventEntity> query = entityManager.createQuery(
            "SELECT e FROM OutboxEventEntity e WHERE e.published = false ORDER BY e.createdAt ASC", OutboxEventEntity.class);
        query.setMaxResults(limit);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<OutboxEvent> findEventsToPublish(Instant before) {
        TypedQuery<OutboxEventEntity> query = entityManager.createQuery(
            "SELECT e FROM OutboxEventEntity e WHERE e.published = false AND e.createdAt < :before ORDER BY e.createdAt ASC", 
            OutboxEventEntity.class);
        query.setParameter("before", before);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public OutboxEvent save(OutboxEvent event) {
        OutboxEventEntity entity = toEntity(event);
        entityManager.persist(entity);
        return toDomain(entity);
    }
    
    @Override
    public void markPublished(UUID id) {
        OutboxEventEntity entity = entityManager.find(OutboxEventEntity.class, id);
        if (entity != null) {
            entity.setPublished(true);
            entity.setPublishedAt(java.time.Instant.now());
        }
    }
    
    @Override
    public void deletePublishedEvents(Instant before) {
        TypedQuery<OutboxEventEntity> query = entityManager.createQuery(
            "DELETE FROM OutboxEventEntity e WHERE e.published = true AND e.createdAt < :before");
        query.setParameter("before", before);
        query.executeUpdate();
    }
    
    private OutboxEvent toDomain(OutboxEventEntity entity) {
        return OutboxEvent.builder()
            .id(entity.getId())
            .eventType(entity.getEventType())
            .payload(entity.getPayload())
            .routingKey(entity.getRoutingKey())
            .createdAt(entity.getCreatedAt())
            .publishedAt(entity.getPublishedAt())
            .published(entity.isPublished())
            .build();
    }
    
    private OutboxEventEntity toEntity(OutboxEvent event) {
        OutboxEventEntity entity = new OutboxEventEntity();
        entity.setId(event.getId());
        entity.setEventType(event.getEventType());
        entity.setPayload(event.getPayload());
        entity.setRoutingKey(event.getRoutingKey());
        entity.setCreatedAt(event.getCreatedAt());
        entity.setPublishedAt(event.getPublishedAt());
        entity.setPublished(event.isPublished());
        return entity;
    }
}
