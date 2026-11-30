package com.echoarchive.audit.domain.repository;

import com.echoarchive.audit.domain.model.AuditLog;
import java.util.List;
import java.util.UUID;

/**
 * Repository interface for audit log management
 */
public interface AuditLogRepository {
    
    AuditLog save(AuditLog auditLog);
    
    List<AuditLog> findByActorUserId(UUID userId);
    
    List<AuditLog> findByOrganizationId(UUID organizationId);
    
    List<AuditLog> findByAction(String action);
    
    List<AuditLog> findByResourceType(String resourceType);
    
    List<AuditLog> findByCreatedAtAfter(java.time.Instant instant);
}