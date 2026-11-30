package com.echoarchive.identity.infrastructure.persistence;

import com.echoarchive.identity.domain.model.UserProfile;
import com.echoarchive.identity.domain.repository.UserProfileRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * JPA implementation of UserProfileRepository
 */
@Repository
@Transactional
public class JpaUserProfileRepository implements UserProfileRepository {
    
    private final UserProfileJpaRepository jpaRepository;
    
    public JpaUserProfileRepository(UserProfileJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }
    
    @Override
    public Optional<UserProfile> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }
    
    @Override
    public Optional<UserProfile> findByEmail(String email) {
        return jpaRepository.findByEmail(email).map(this::toDomain);
    }
    
    @Override
    public UserProfile save(UserProfile userProfile) {
        var entity = jpaRepository.save(fromDomain(userProfile));
        return toDomain(entity);
    }
    
    @Override
    public void delete(UserProfile userProfile) {
        jpaRepository.deleteById(userProfile.getId());
    }
    
    private UserProfile toDomain(UserProfileEntity entity) {
        return UserProfile.builder()
            .id(entity.getId())
            .displayName(entity.getDisplayName())
            .email(entity.getEmail())
            .preferredLanguage(entity.getPreferredLanguage())
            .status(UserProfile.Status.valueOf(entity.getStatus()))
            .createdAt(entity.getCreatedAt())
            .updatedAt(entity.getUpdatedAt())
            .lastLoginAt(entity.getLastLoginAt())
            .build();
    }
    
    private UserProfileEntity fromDomain(UserProfile userProfile) {
        var entity = new UserProfileEntity();
        entity.setId(userProfile.getId());
        entity.setDisplayName(userProfile.getDisplayName());
        entity.setEmail(userProfile.getEmail());
        entity.setPreferredLanguage(userProfile.getPreferredLanguage());
        entity.setStatus(userProfile.getStatus().name());
        entity.setCreatedAt(userProfile.getCreatedAt());
        entity.setUpdatedAt(userProfile.getUpdatedAt());
        entity.setLastLoginAt(userProfile.getLastLoginAt());
        return entity;
    }
}