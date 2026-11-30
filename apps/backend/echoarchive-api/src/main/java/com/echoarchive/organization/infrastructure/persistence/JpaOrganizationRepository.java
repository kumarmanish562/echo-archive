package com.echoarchive.organization.infrastructure.persistence;

import com.echoarchive.organization.domain.model.Organization;
import com.echoarchive.organization.domain.repository.OrganizationRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JPA implementation of OrganizationRepository
 */
@Repository
@Transactional
public class JpaOrganizationRepository implements OrganizationRepository {
    
    private final OrganizationJpaRepository jpaRepository;
    
    public JpaOrganizationRepository(OrganizationJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }
    
    @Override
    public Optional<Organization> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }
    
    @Override
    public Optional<Organization> findBySlug(String slug) {
        return jpaRepository.findBySlug(slug).map(this::toDomain);
    }
    
    @Override
    public List<Organization> findByUserId(UUID userId) {
        return jpaRepository.findByCreatedById(userId).stream()
            .map(this::toDomain)
            .toList();
    }
    
    @Override
    public List<Organization> findAll() {
        return jpaRepository.findAll().stream()
            .map(this::toDomain)
            .toList();
    }
    
    @Override
    public Organization save(Organization organization) {
        var entity = jpaRepository.save(fromDomain(organization));
        return toDomain(entity);
    }
    
    @Override
    public void delete(Organization organization) {
        jpaRepository.deleteById(organization.getId());
    }
    
    private Organization toDomain(OrganizationEntity entity) {
        return Organization.builder()
            .id(entity.getId())
            .name(entity.getName())
            .slug(entity.getSlug())
            .description(entity.getDescription())
            .status(Organization.Status.valueOf(entity.getStatus()))
            .createdById(entity.getCreatedById())
            .createdAt(entity.getCreatedAt())
            .updatedAt(entity.getUpdatedAt())
            .build();
    }
    
    private OrganizationEntity fromDomain(Organization organization) {
        var entity = new OrganizationEntity();
        entity.setId(organization.getId());
        entity.setName(organization.getName());
        entity.setSlug(organization.getSlug());
        entity.setDescription(organization.getDescription());
        entity.setStatus(organization.getStatus().name());
        entity.setCreatedById(organization.getCreatedById());
        entity.setCreatedAt(organization.getCreatedAt());
        entity.setUpdatedAt(organization.getUpdatedAt());
        return entity;
    }
}