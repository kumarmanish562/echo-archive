package com.echoarchive.authorization.domain.repository;

import com.echoarchive.authorization.domain.model.Role;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for role management
 */
public interface RoleRepository {
    
    Optional<Role> findById(UUID id);
    
    Optional<Role> findByCode(String code);
    
    List<Role> findByScope(Role.Scope scope);
    
    List<Role> findAll();
    
    Role save(Role role);
}