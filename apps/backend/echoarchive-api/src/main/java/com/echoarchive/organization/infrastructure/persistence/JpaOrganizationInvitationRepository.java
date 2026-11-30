package com.echoarchive.organization.infrastructure.persistence;

import com.echoarchive.organization.domain.model.OrganizationInvitation;
import com.echoarchive.organization.domain.repository.OrganizationInvitationRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JPA implementation of OrganizationInvitationRepository
 */
@Repository
@Transactional
public class JpaOrganizationInvitationRepository implements OrganizationInvitationRepository {
    
    private final OrganizationInvitationJpaRepository jpaRepository;
    
    public JpaOrganizationInvitationRepository(OrganizationInvitationJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }
    
    @Override
    public Optional<OrganizationInvitation> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }
    
    @Override
    public Optional<OrganizationInvitation> findByTokenHash(String tokenHash) {
        return jpaRepository.findByTokenHash(tokenHash).map(this::toDomain);
    }
    
    @Override
    public List<OrganizationInvitation> findByOrganizationId(UUID organizationId) {
        return jpaRepository.findByOrganizationId(organizationId).stream()
            .map(this::toDomain)
            .toList();
    }
    
    @Override
    public List<OrganizationInvitation> findByInvitedEmail(String email) {
        return jpaRepository.findByInvitedEmail(email).stream()
            .map(this::toDomain)
            .toList();
    }
    
    @Override
    public List<OrganizationInvitation> findByStatusAndExpiresBefore(OrganizationInvitation.Status status, Instant instant) {
        return jpaRepository.findByStatusAndExpiresBefore(status.name(), instant).stream()
            .map(this::toDomain)
            .toList();
    }
    
    @Override
    public OrganizationInvitation save(OrganizationInvitation invitation) {
        var entity = jpaRepository.save(fromDomain(invitation));
        return toDomain(entity);
    }
    
    @Override
    public void delete(OrganizationInvitation invitation) {
        jpaRepository.deleteById(invitation.getId());
    }
    
    private OrganizationInvitation toDomain(OrganizationInvitationEntity entity) {
        return OrganizationInvitation.builder()
            .id(entity.getId())
            .organizationId(entity.getOrganizationId())
            .invitedEmail(entity.getInvitedEmail())
            .roleId(entity.getRoleId())
            .tokenHash(entity.getTokenHash())
            .status(OrganizationInvitation.Status.valueOf(entity.getStatus()))
            .expiresAt(entity.getExpiresAt())
            .acceptedById(entity.getAcceptedById())
            .createdById(entity.getCreatedById())
            .createdAt(entity.getCreatedAt())
            .build();
    }
    
    private OrganizationInvitationEntity fromDomain(OrganizationInvitation invitation) {
        var entity = new OrganizationInvitationEntity();
        entity.setId(invitation.getId());
        entity.setOrganizationId(invitation.getOrganizationId());
        entity.setInvitedEmail(invitation.getInvitedEmail());
        entity.setRoleId(invitation.getRoleId());
        entity.setTokenHash(invitation.getTokenHash());
        entity.setStatus(invitation.getStatus().name());
        entity.setExpiresAt(invitation.getExpiresAt());
        entity.setAcceptedById(invitation.getAcceptedById());
        entity.setCreatedById(invitation.getCreatedById());
        entity.setCreatedAt(invitation.getCreatedAt());
        return entity;
    }
}