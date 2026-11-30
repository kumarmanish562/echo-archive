package com.echoarchive.language.infrastructure.persistence;

import com.echoarchive.language.domain.model.Language;
import com.echoarchive.language.domain.repository.LanguageRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

/**
 * JPA repository implementation for language management
 */
@Repository
public class LanguageRepositoryImpl implements LanguageRepository {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Override
    public Optional<Language> findById(UUID id) {
        LanguageEntity entity = entityManager.find(LanguageEntity.class, id);
        return Optional.ofNullable(entity).map(this::toDomain);
    }
    
    @Override
    public Optional<Language> findByCode(String code) {
        TypedQuery<LanguageEntity> query = entityManager.createQuery(
            "SELECT e FROM LanguageEntity e WHERE e.code = :code", LanguageEntity.class);
        query.setParameter("code", code);
        return Optional.ofNullable(query.getSingleResult()).map(this::toDomain);
    }
    
    @Override
    public List<Language> findAllActive() {
        TypedQuery<LanguageEntity> query = entityManager.createQuery(
            "SELECT e FROM LanguageEntity e WHERE e.active = true", LanguageEntity.class);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<Language> findByFamily(String family) {
        TypedQuery<LanguageEntity> query = entityManager.createQuery(
            "SELECT e FROM LanguageEntity e WHERE e.family = :family", LanguageEntity.class);
        query.setParameter("family", family);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<Language> searchByName(String searchTerm) {
        TypedQuery<LanguageEntity> query = entityManager.createQuery(
            "SELECT e FROM LanguageEntity e WHERE LOWER(e.name) LIKE LOWER(:searchTerm) " +
            "OR LOWER(e.nativeName) LIKE LOWER(:searchTerm)", LanguageEntity.class);
        query.setParameter("searchTerm", "%" + searchTerm + "%");
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public Language save(Language language) {
        LanguageEntity entity = toEntity(language);
        entityManager.persist(entity);
        return toDomain(entity);
    }
    
    @Override
    public void delete(Language language) {
        LanguageEntity entity = entityManager.find(LanguageEntity.class, language.getId());
        if (entity != null) {
            entityManager.remove(entity);
        }
    }
    
    private Language toDomain(LanguageEntity entity) {
        return Language.builder()
            .id(entity.getId())
            .code(entity.getCode())
            .name(entity.getName())
            .nativeName(entity.getNativeName())
            .family(entity.getFamily())
            .active(entity.isActive())
            .rightToLeft(entity.isRightToLeft())
            .createdAt(entity.getCreatedAt())
            .updatedAt(entity.getUpdatedAt())
            .build();
    }
    
    private LanguageEntity toEntity(Language language) {
        LanguageEntity entity = new LanguageEntity();
        entity.setId(language.getId());
        entity.setCode(language.getCode());
        entity.setName(language.getName());
        entity.setNativeName(language.getNativeName());
        entity.setFamily(language.getFamily());
        entity.setActive(language.isActive());
        entity.setRightToLeft(language.isRightToLeft());
        entity.setCreatedAt(language.getCreatedAt());
        entity.setUpdatedAt(language.getUpdatedAt());
        return entity;
    }
}
