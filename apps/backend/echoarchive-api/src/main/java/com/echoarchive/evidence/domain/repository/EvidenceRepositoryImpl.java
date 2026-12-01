package com.echoarchive.evidence.infrastructure.persistence;

import com.echoarchive.evidence.domain.model.Evidence;
import com.echoarchive.evidence.domain.repository.EvidenceRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

/**
 * JPA repository implementation for evidence management
 */
@Repository
public class EvidenceRepositoryImpl implements EvidenceRepository {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Override
    public Optional<Evidence> findById(UUID id) {
        EvidenceEntity entity = entityManager.find(EvidenceEntity.class, id);
        return Optional.ofNullable(entity).map(this::toDomain);
    }
    
    @Override
    public List<Evidence> findByArchiveRecordId(UUID archiveRecordId) {
        TypedQuery<EvidenceEntity> query = entityManager.createQuery(
            "SELECT e FROM EvidenceEntity e WHERE e.archiveRecordId = :archiveRecordId", EvidenceEntity.class);
        query.setParameter("archiveRecordId", archiveRecordId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<Evidence> findByClaimId(UUID claimId) {
        TypedQuery<EvidenceEntity> query = entityManager.createQuery(
            "SELECT e FROM EvidenceEntity e WHERE e.claimId = :claimId", EvidenceEntity.class);
        query.setParameter("claimId", claimId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<Evidence> findByOrganizationId(UUID organizationId) {
        TypedQuery<EvidenceEntity> query = entityManager.createQuery(
            "SELECT e FROM EvidenceEntity e WHERE e.organizationId = :organizationId", EvidenceEntity.class);
        query.setParameter("organizationId", organizationId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<Evidence> findByStatus(Evidence.EvidenceStatus status) {
        TypedQuery<EvidenceEntity> query = entityManager.createQuery(
            "SELECT e FROM EvidenceEntity e WHERE e.evidenceStatus = :status", EvidenceEntity.class);
        query.setParameter("status", status);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<Evidence> findWithMediaAsset(UUID mediaAssetId) {
        TypedQuery<EvidenceEntity> query = entityManager.createQuery(
            "SELECT e FROM EvidenceEntity e WHERE e.mediaAssetId = :mediaAssetId", EvidenceEntity.class);
        query.setParameter("mediaAssetId", mediaAssetId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public Evidence save(Evidence evidence) {
        EvidenceEntity entity = toEntity(evidence);
        entityManager.persist(entity);
        return toDomain(entity);
    }
    
    @Override
    public void delete(Evidence evidence) {
        EvidenceEntity entity = entityManager.find(EvidenceEntity.class, evidence.getId());
        if (entity != null) {
            entityManager.remove(entity);
        }
    }
    
    private Evidence toDomain(EvidenceEntity entity) {
        return Evidence.builder()
            .id(entity.getId())
            .organizationId(entity.getOrganizationId())
            .archiveRecordId(entity.getArchiveRecordId())
            .evidenceType(entity.getEvidenceType())
            .title(entity.getTitle())
            .description(entity.getDescription())
            .mediaAssetId(entity.getMediaAssetId())
            .externalSourceUrl(entity.getExternalSourceUrl())
            .publisher(entity.getPublisher())
            .author(entity.getAuthor())
            .publicationDate(entity.getPublicationDate())
            .referenceIdentifier(entity.getReferenceIdentifier())
            .accessDate(entity.getAccessDate())
            .evidenceStatus(entity.getEvidenceStatus())
            .submittedBy(entity.getSubmittedBy())
            .submittedAt(entity.getSubmittedAt())
            .build();
    }
    
    private EvidenceEntity toEntity(Evidence evidence) {
        EvidenceEntity entity = new EvidenceEntity();
        entity.setId(evidence.getId());
        entity.setOrganizationId(evidence.getOrganizationId());
        entity.setArchiveRecordId(evidence.getArchiveRecordId());
        entity.setEvidenceType(evidence.getEvidenceType());
        entity.setTitle(evidence.getTitle());
        entity.setDescription(evidence.getDescription());
        entity.setMediaAssetId(evidence.getMediaAssetId());
        entity.setExternalSourceUrl(evidence.getExternalSourceUrl());
        entity.setPublisher(evidence.getPublisher());
        entity.setAuthor(evidence.getAuthor());
        entity.setPublicationDate(evidence.getPublicationDate());
        entity.setReferenceIdentifier(evidence.getReferenceIdentifier());
        entity.setAccessDate(evidence.getAccessDate());
        entity.setEvidenceStatus(evidence.getEvidenceStatus());
        entity.setSubmittedBy(evidence.getSubmittedBy());
        entity.setSubmittedAt(evidence.getSubmittedAt());
        return entity;
    }
}
