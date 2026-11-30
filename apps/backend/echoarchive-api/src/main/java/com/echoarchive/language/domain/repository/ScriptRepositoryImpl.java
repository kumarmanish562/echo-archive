package com.echoarchive.language.infrastructure.persistence;

import com.echoarchive.language.domain.model.Script;
import com.echoarchive.language.domain.repository.ScriptRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

/**
 * JPA repository implementation for script management
 */
@Repository
public class ScriptRepositoryImpl implements ScriptRepository {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Override
    public Optional<Script> findById(UUID id) {
        ScriptEntity entity = entityManager.find(ScriptEntity.class, id);
        return Optional.ofNullable(entity).map(this::toDomain);
    }
    
    @Override
    public Optional<Script> findByCode(String code) {
        TypedQuery<ScriptEntity> query = entityManager.createQuery(
            "SELECT e FROM ScriptEntity e WHERE e.code = :code", ScriptEntity.class);
        query.setParameter("code", code);
        return Optional.ofNullable(query.getSingleResult()).map(this::toDomain);
    }
    
    @Override
    public List<Script> findAll() {
        TypedQuery<ScriptEntity> query = entityManager.createQuery(
            "SELECT e FROM ScriptEntity e", ScriptEntity.class);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<Script> findByRightToLeft(boolean rightToLeft) {
        TypedQuery<ScriptEntity> query = entityManager.createQuery(
            "SELECT e FROM ScriptEntity e WHERE e.rightToLeft = :rightToLeft", ScriptEntity.class);
        query.setParameter("rightToLeft", rightToLeft);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public Script save(Script script) {
        ScriptEntity entity = toEntity(script);
        entityManager.persist(entity);
        return toDomain(entity);
    }
    
    @Override
    public void delete(Script script) {
        ScriptEntity entity = entityManager.find(ScriptEntity.class, script.getId());
        if (entity != null) {
            entityManager.remove(entity);
        }
    }
    
    private Script toDomain(ScriptEntity entity) {
        return Script.builder()
            .id(entity.getId())
            .code(entity.getCode())
            .name(entity.getName())
            .unicodeScript(entity.getUnicodeScript())
            .rightToLeft(entity.isRightToLeft())
            .createdAt(entity.getCreatedAt())
            .build();
    }
    
    private ScriptEntity toEntity(Script script) {
        ScriptEntity entity = new ScriptEntity();
        entity.setId(script.getId());
        entity.setCode(script.getCode());
        entity.setName(script.getName());
        entity.setUnicodeScript(script.getUnicodeScript());
        entity.setRightToLeft(script.isRightToLeft());
        entity.setCreatedAt(script.getCreatedAt());
        return entity;
    }
}
