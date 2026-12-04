package com.echoarchive.identity.infrastructure.persistence;

import com.echoarchive.identity.domain.model.UserIdentity;
import com.echoarchive.identity.domain.repository.UserIdentityRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * JPA implementation of UserIdentityRepository
 */
@Repository
@Transactional
public class JpaUserIdentityRepository implements UserIdentityRepository {
    
    private final UserIdentityJpaRepository jpaRepository;
    
    public JpaUserIdentityRepository(UserIdentityJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }
    
    @Override
    public Optional<UserIdentity> findByProviderAndSubject(String provider, String subject) {
        return jpaRepository.findByProviderAndProviderSubject(provider, subject).map(this::toDomain);
    }
    
    @Override
    public Optional<UserIdentity> findByUserId(UUID userId) {
        return jpaRepository.findByUserId(userId).stream().findFirst().map(this::toDomain);
    }
    
    @Override
    public UserIdentity save(UserIdentity userIdentity) {
        var entity = jpaRepository.save(fromDomain(userIdentity));
        return toDomain(entity);
    }
    
    @Override
    public void delete(UserIdentity userIdentity) {
        jpaRepository.deleteById(userIdentity.getId());
    }
    
    private UserIdentity toDomain(UserIdentityEntity entity) {
        return UserIdentity.builder()
            .id(entity.getId())
            .userId(entity.getUserId())
            .provider(UserIdentity.Provider.valueOf(entity.getProvider()))
            .providerSubject(entity.getProviderSubject())
            .createdAt(entity.getCreatedAt())
            .build();
    }
    
    private UserIdentityEntity fromDomain(UserIdentity userIdentity) {
        var entity = new UserIdentityEntity();
        entity.setId(userIdentity.getId());
        entity.setUserId(userIdentity.getUserId());
        entity.setProvider(userIdentity.getProvider().name());
        entity.setProviderSubject(userIdentity.getProviderSubject());
        entity.setCreatedAt(userIdentity.getCreatedAt());
        return entity;
    }
}