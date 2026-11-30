package com.echoarchive.language.infrastructure.persistence;

import com.echoarchive.language.domain.model.RecordLanguage;
import com.echoarchive.language.domain.repository.RecordLanguageRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

/**
 * JPA repository implementation for record language metadata
 */
@Repository
public class RecordLanguageRepositoryImpl implements RecordLanguageRepository {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Override
    public Optional<RecordLanguage> findById(UUID id) {
        RecordLanguageEntity entity = entityManager.find(RecordLanguageEntity.class, id);
        return Optional.ofNullable(entity).map(this::toDomain);
    }
    
    @Override
    public List<RecordLanguage> findByArchiveRecordId(UUID archiveRecordId) {
        TypedQuery<RecordLanguageEntity> query = entityManager.createQuery(
            "SELECT e FROM RecordLanguageEntity e WHERE e.archiveRecordId = :archiveRecordId", RecordLanguageEntity.class);
        query.setParameter("archiveRecordId", archiveRecordId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public Optional<RecordLanguage> findByArchiveRecordIdAndIsOriginal(UUID archiveRecordId) {
        TypedQuery<RecordLanguageEntity> query = entityManager.createQuery(
            "SELECT e FROM RecordLanguageEntity e WHERE e.archiveRecordId = :archiveRecordId AND e.isOriginal = true", 
            RecordLanguageEntity.class);
        query.setParameter("archiveRecordId", archiveRecordId);
        return Optional.ofNullable(query.getSingleResult()).map(this::toDomain);
    }
    
    @Override
    public List<RecordLanguage> findByLanguageId(UUID languageId) {
        TypedQuery<RecordLanguageEntity> query = entityManager.createQuery(
            "SELECT e FROM RecordLanguageEntity e WHERE e.languageId = :languageId", RecordLanguageEntity.class);
        query.setParameter("languageId", languageId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public RecordLanguage save(RecordLanguage recordLanguage) {
        RecordLanguageEntity entity = toEntity(recordLanguage);
        entityManager.persist(entity);
        return toDomain(entity);
    }
    
    @Override
    public void delete(RecordLanguage recordLanguage) {
        RecordLanguageEntity entity = entityManager.find(RecordLanguageEntity.class, recordLanguage.getId());
        if (entity != null) {
            entityManager.remove(entity);
        }
    }
    
    private RecordLanguage toDomain(RecordLanguageEntity entity) {
        return RecordLanguage.builder()
            .id(entity.getId())
            .archiveRecordId(entity.getArchiveRecordId())
            .languageId(entity.getLanguageId())
            .dialectId(entity.getDialectId())
            .isOriginal(entity.isOriginal())
            .createdAt(entity.getCreatedAt())
            .build();
    }
    
    private RecordLanguageEntity toEntity(RecordLanguage recordLanguage) {
        RecordLanguageEntity entity = new RecordLanguageEntity();
        entity.setId(recordLanguage.getId());
        entity.setArchiveRecordId(recordLanguage.getArchiveRecordId());
        entity.setLanguageId(recordLanguage.getLanguageId());
        entity.setDialectId(recordLanguage.getDialectId());
        entity.setOriginal(recordLanguage.isOriginal());
        entity.setCreatedAt(recordLanguage.getCreatedAt());
        return entity;
    }
}
