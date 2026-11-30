package com.echoarchive.identity.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for user identities
 */
@Repository
public interface UserIdentityJpaRepository extends JpaRepository<UserIdentityEntity, UUID> {
    
    Optional<UserIdentityEntity> findByProviderAndProviderSubject(String provider, String subject);
    
    @Query("SELECT ui FROM UserIdentityEntity ui WHERE ui.userId = :userId")
    List<UserIdentityEntity> findByUserId(UUID userId);
}