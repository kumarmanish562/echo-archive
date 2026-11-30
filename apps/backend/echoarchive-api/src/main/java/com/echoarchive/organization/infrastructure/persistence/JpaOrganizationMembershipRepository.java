package com.echoarchive.organization.infrastructure.persistence;

import com.echoarchive.organization.domain.model.OrganizationMembership;
import com.echoarchive.organization.domain.repository.OrganizationMembershipRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JPA implementation of OrganizationMembershipRepository
 */
@Repository
@Transactional
public class JpaOrganizationMembershipRepository implements OrganizationMembershipRepository {
    
    private final OrganizationMembershipJpaRepository jpaRepository;
    
    public JpaOrganizationMembershipRepository(OrganizationMembershipJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }
    
    @Override
    public Optional<OrganizationMembership> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }
    
    @Override
    public Optional<OrganizationMembership> findByOrganizationIdAndUserId(UUID organizationId, UUID userId) {
        return jpaRepository.findByOrganizationIdAndUserId(organizationId, userId).map(this::toDomain);
    }
    
    @Override
    public List<OrganizationMembership> findByOrganizationId(UUID organizationId) {
        return jpaRepository.findByOrganizationId(organizationId).stream()
            .map(this::toDomain)
            .toList();
    }
    
    @Override
    public List<OrganizationMembership> findByUserId(UUID userId) {
        return jpaRepository.findByUserId(userId).stream()
            .map(this::toDomain)
            .toList();
    }
    
    @Override
    public List<OrganizationMembership> findByOrganizationIdAndStatus(UUID organizationId, OrganizationMembership.Status status) {
        return jpaRepository.findByOrganizationIdAndStatus(organizationId, status.name()).stream()
            .map(this::toDomain)
            .toList();
    }
    
    @Override
    public OrganizationMembership save(OrganizationMembership membership) {
        var entity = jpaRepository.save(fromDomain(membership));
        return toDomain(entity);
    }
    
    @Override
    public void delete(OrganizationMembership membership) {
        jpaRepository.deleteById(membership.getId());
    }
    
    private OrganizationMembership toDomain(OrganizationMembershipEntity entity) {
        return OrganizationMembership.builder()
            .id(entity.getId())
            .organizationId(entity.getOrganizationId())
            .userId(entity.getUserId())
            .roleId(entity.getRoleId())
            .status(OrganizationMembership.Status.valueOf(entity.getStatus()))
            .joinedAt(entity.getJoinedAt())
            .createdAt(entity.getCreatedAt())
            .build();
    }
    
    private OrganizationMembershipEntity fromDomain(OrganizationMembership membership) {
        var entity = new OrganizationMembershipEntity();
        entity.setId(membership.getId());
        entity.setOrganizationId(membership.getOrganizationId());
        entity.setUserId(membership.getUserId());
        entity.setRoleId(membership.getRoleId());
        entity.setStatus(membership.getStatus().name());
        entity.setJoinedAt(membership.getJoinedAt());
        entity.setCreatedAt(membership.getCreatedAt());
        return entity;
    }
}