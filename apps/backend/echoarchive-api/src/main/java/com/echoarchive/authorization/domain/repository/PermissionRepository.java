package com.echoarchive.authorization.domain.repository;

import com.echoarchive.authorization.domain.model.Permission;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for permission management
 */
public interface PermissionRepository {
    
    Optional<Permission> findById(UUID id);
    
    Optional<Permission> findByCode(String code);
    
    List<Permission> findAll();
    
    Permission save(Permission permission);
}