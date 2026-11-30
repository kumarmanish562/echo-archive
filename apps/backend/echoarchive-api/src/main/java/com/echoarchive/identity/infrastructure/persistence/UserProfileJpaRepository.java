package com.echoarchive.identity.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for user profiles
 */
@Repository
public interface UserProfileJpaRepository extends JpaRepository<UserProfileEntity, UUID> {
    
    Optional<UserProfileEntity> findByEmail(String email);
}