package com.echoarchive.authorization.domain.repository;

import com.echoarchive.authorization.domain.model.RolePermission;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for role-permission mapping
 */
public interface RolePermissionRepository {
    
    Optional<RolePermission> findById(UUID id);
    
    List<RolePermission> findByRoleId(UUID roleId);
    
    List<RolePermission> findByPermissionId(UUID permissionId);
    
    List<UUID> findPermissionIdsByRoleId(UUID roleId);
    
    RolePermission save(RolePermission rolePermission);
    
    void delete(RolePermission rolePermission);
}