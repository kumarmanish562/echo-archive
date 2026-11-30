package com.echoarchive.language.infrastructure.persistence;

import com.echoarchive.language.domain.model.Dialect;
import com.echoarchive.language.domain.repository.DialectRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

/**
 * JPA repository implementation for dialect management
 */
@Repository
public class DialectRepositoryImpl implements DialectRepository {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Override
    public Optional<Dialect> findById(UUID id) {
        DialectEntity entity = entityManager.find(DialectEntity.class, id);
        return Optional.ofNullable(entity).map(this::toDomain);
    }
    
    @Override
    public List<Dialect> findByLanguageId(UUID languageId) {
        TypedQuery<DialectEntity> query = entityManager.createQuery(
            "SELECT e FROM DialectEntity e WHERE e.languageId = :languageId", DialectEntity.class);
        query.setParameter("languageId", languageId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<Dialect> findByRegion(String region) {
        TypedQuery<DialectEntity> query = entityManager.createQuery(
            "SELECT e FROM DialectEntity e WHERE e.region = :region", DialectEntity.class);
        query.setParameter("region", region);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<Dialect> findByCommunityName(String communityName) {
        TypedQuery<DialectEntity> query = entityManager.createQuery(
            "SELECT e FROM DialectEntity e WHERE e.communityName = :communityName", DialectEntity.class);
        query.setParameter("communityName", communityName);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<Dialect> findActiveByLanguageId(UUID languageId) {
        TypedQuery<DialectEntity> query = entityManager.createQuery(
            "SELECT e FROM DialectEntity e WHERE e.languageId = :languageId AND e.active = true", DialectEntity.class);
        query.setParameter("languageId", languageId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public Dialect save(Dialect dialect) {
        DialectEntity entity = toEntity(dialect);
        entityManager.persist(entity);
        return toDomain(entity);
    }
    
    @Override
    public void delete(Dialect dialect) {
        DialectEntity entity = entityManager.find(DialectEntity.class, dialect.getId());
        if (entity != null) {
            entityManager.remove(entity);
        }
    }
    
    private Dialect toDomain(DialectEntity entity) {
        return Dialect.builder()
            .id(entity.getId())
            .languageId(entity.getLanguageId())
            .name(entity.getName())
            .region(entity.getRegion())
            .description(entity.getDescription())
            .communityName(entity.getCommunityName())
            .active(entity.isActive())
            .createdAt(entity.getCreatedAt())
            .updatedAt(entity.getUpdatedAt())
            .build();
    }
    
    private DialectEntity toEntity(Dialect dialect) {
        DialectEntity entity = new DialectEntity();
        entity.setId(dialect.getId());
        entity.setLanguageId(dialect.getLanguageId());
        entity.setName(dialect.getName());
        entity.setRegion(dialect.getRegion());
        entity.setDescription(dialect.getDescription());
        entity.setCommunityName(dialect.getCommunityName());
        entity.setActive(dialect.isActive());
        entity.setCreatedAt(dialect.getCreatedAt());
        entity.setUpdatedAt(dialect.getUpdatedAt());
        return entity;
    }
}
