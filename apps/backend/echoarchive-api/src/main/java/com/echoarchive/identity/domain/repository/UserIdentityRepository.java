package com.echoarchive.identity.domain.repository;

import com.echoarchive.identity.domain.model.UserIdentity;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for user identity management
 */
public interface UserIdentityRepository {
    
    Optional<UserIdentity> findByProviderAndSubject(String provider, String subject);
    
    Optional<UserIdentity> findByUserId(UUID userId);
    
    UserIdentity save(UserIdentity userIdentity);
    
    void delete(UserIdentity userIdentity);
}