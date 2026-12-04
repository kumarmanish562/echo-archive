package com.echoarchive.provenance.infrastructure.persistence;

import com.echoarchive.provenance.domain.model.ProvenanceRecord;
import com.echoarchive.provenance.domain.repository.ProvenanceRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

/**
 * JPA repository implementation for provenance management
 */
@Repository
public class ProvenanceRepositoryImpl implements ProvenanceRepository {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Override
    public Optional<ProvenanceRecord> findById(UUID id) {
        ProvenanceRecordEntity entity = entityManager.find(ProvenanceRecordEntity.class, id);
        return Optional.ofNullable(entity).map(this::toDomain);
    }
    
    @Override
    public List<ProvenanceRecord> findByArchiveRecordId(UUID archiveRecordId) {
        TypedQuery<ProvenanceRecordEntity> query = entityManager.createQuery(
            "SELECT e FROM ProvenanceRecordEntity e WHERE e.archiveRecordId = :archiveRecordId", ProvenanceRecordEntity.class);
        query.setParameter("archiveRecordId", archiveRecordId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<ProvenanceRecord> findByMediaAssetId(UUID mediaAssetId) {
        TypedQuery<ProvenanceRecordEntity> query = entityManager.createQuery(
            "SELECT e FROM ProvenanceRecordEntity e WHERE e.mediaAssetId = :mediaAssetId", ProvenanceRecordEntity.class);
        query.setParameter("mediaAssetId", mediaAssetId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<ProvenanceRecord> findByOrganizationId(UUID organizationId) {
        TypedQuery<ProvenanceRecordEntity> query = entityManager.createQuery(
            "SELECT e FROM ProvenanceRecordEntity e WHERE e.organizationId = :organizationId", ProvenanceRecordEntity.class);
        query.setParameter("organizationId", organizationId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<ProvenanceRecord> findBySourceType(String sourceType) {
        TypedQuery<ProvenanceRecordEntity> query = entityManager.createQuery(
            "SELECT e FROM ProvenanceRecordEntity e WHERE e.sourceType = :sourceType", ProvenanceRecordEntity.class);
        query.setParameter("sourceType", sourceType);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public ProvenanceRecord save(ProvenanceRecord record) {
        ProvenanceRecordEntity entity = toEntity(record);
        entityManager.persist(entity);
        return toDomain(entity);
    }
    
    @Override
    public void delete(ProvenanceRecord record) {
        ProvenanceRecordEntity entity = entityManager.find(ProvenanceRecordEntity.class, record.getId());
        if (entity != null) {
            entityManager.remove(entity);
        }
    }
    
    private ProvenanceRecord toDomain(ProvenanceRecordEntity entity) {
        return ProvenanceRecord.builder()
            .id(entity.getId())
            .organizationId(entity.getOrganizationId())
            .archiveRecordId(entity.getArchiveRecordId())
            .mediaAssetId(entity.getMediaAssetId())
            .sourceType(entity.getSourceType())
            .sourceName(entity.getSourceName())
            .collectionDate(entity.getCollectionDate() != null ? entity.getCollectionDate().toLocalDate() : null)
            .collectionDatePrecision(entity.getCollectionDatePrecision())
            .originalCreationDate(entity.getOriginalCreationDate() != null ? entity.getOriginalCreationDate().toLocalDate() : null)
            .creationDatePrecision(entity.getCreationDatePrecision())
            .collectionLocation(entity.getCollectionLocation())
            .acquisitionMethod(entity.getAcquisitionMethod())
            .attributionStatement(entity.getAttributionStatement())
            .rightsReference(entity.getRightReference())
            .confidence(entity.getConfidence())
            .notes(entity.getNotes())
            .createdBy(entity.getCreatedBy())
            .createdAt(entity.getCreatedAt())
            .updatedAt(entity.getUpdatedAt())
            .build();
    }
    
    private ProvenanceRecordEntity toEntity(ProvenanceRecord record) {
        ProvenanceRecordEntity entity = new ProvenanceRecordEntity();
        entity.setId(record.getId());
        entity.setOrganizationId(record.getOrganizationId());
        entity.setArchiveRecordId(record.getArchiveRecordId());
        entity.setMediaAssetId(record.getMediaAssetId());
        entity.setSourceType(record.getSourceType());
        entity.setSourceName(record.getSourceName());
        entity.setCollectionDate(record.getCollectionDate() != null ? record.getCollectionDate().atStartOfDay() : null);
        entity.setCollectionDatePrecision(record.getCollectionDatePrecision());
        entity.setOriginalCreationDate(record.getOriginalCreationDate() != null ? record.getOriginalCreationDate().atStartOfDay() : null);
        entity.setCreationDatePrecision(record.getCreationDatePrecision());
        entity.setCollectionLocation(record.getCollectionLocation());
        entity.setAcquisitionMethod(record.getAcquisitionMethod());
        entity.setAttributionStatement(record.getAttributionStatement());
        entity.setRightReference(record.getRightsReference());
        entity.setConfidence(record.getConfidence());
        entity.setNotes(record.getNotes());
        entity.setCreatedBy(record.getCreatedBy());
        entity.setCreatedAt(record.getCreatedAt());
        entity.setUpdatedAt(record.getUpdatedAt());
        return entity;
    }
}
