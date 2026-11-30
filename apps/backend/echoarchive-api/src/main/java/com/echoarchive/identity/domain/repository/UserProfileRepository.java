package com.echoarchive.identity.domain.repository;

import com.echoarchive.identity.domain.model.UserProfile;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for user profile management
 */
public interface UserProfileRepository {
    
    Optional<UserProfile> findById(UUID id);
    
    Optional<UserProfile> findByEmail(String email);
    
    UserProfile save(UserProfile userProfile);
    
    void delete(UserProfile userProfile);
}