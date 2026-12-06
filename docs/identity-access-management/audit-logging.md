# Audit Logging

## Overview

All administrative and security actions are logged to the audit_logs table.

## Audit Event Types

### Organization Events

| Event | Description | Resource Type |
|-------|-------------|---------------|
| ORGANIZATION_CREATED | New organization created | ORGANIZATION |
| ORGANIZATION_UPDATED | Organization details changed | ORGANIZATION |
| ORGANIZATION_SUSPENDED | Organization suspended | ORGANIZATION |
| ORGANIZATION_REACTIVATED | Organization reactivated | ORGANIZATION |
| ORGANIZATION_DELETED | Organization soft deleted | ORGANIZATION |

### Membership Events

| Event | Description | Resource Type |
|-------|-------------|---------------|
| MEMBER_INVITED | New invitation created | ORGANIZATION_INVITATION |
| MEMBER_JOINED | Invitation accepted | ORGANIZATION_MEMBERSHIP |
| MEMBER_ROLE_UPDATED | Role changed | ORGANIZATION_MEMBERSHIP |
| MEMBER_SUSPENDED | Membership suspended | ORGANIZATION_MEMBERSHIP |
| MEMBER_REACTIVATED | Suspended membership reactivated | ORGANIZATION_MEMBERSHIP |
| MEMBER_REMOVED | Membership removed | ORGANIZATION_MEMBERSHIP |
| INVITATION_REVOKED | Invitation revoked | ORGANIZATION_INVITATION |
| INVITATION_EXPIRED | Invitation expired | ORGANIZATION_INVITATION |

### Security Events

| Event | Description | Resource Type |
|-------|-------------|---------------|
| ACCESS_DENIED | Unauthorized access attempt | SECURITY |
| TOKEN_INVALID | Invalid token presented | SECURITY |
| TOKEN_EXPIRED | Expired token used | SECURITY |
| LOGIN_FAILED | Failed login attempt | SECURITY |
| LOGIN_SUCCESS | Successful login | SECURITY |
| PASSWORD_RESET | Password reset initiated | SECURITY |

## Audit Log Structure

### Database Schema

```sql
CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_user_id UUID REFERENCES users(id),
    organization_id UUID REFERENCES organizations(id),
    action VARCHAR(100) NOT NULL,
    resource_type VARCHAR(50) NOT NULL,
    resource_id UUID,
    request_id UUID,
    before_values JSONB,
    after_values JSONB,
    metadata JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
```

### Example Audit Log

```json
{
  "id": "audit-uuid",
  "actor_user_id": "user-uuid",
  "organization_id": "organization-uuid",
  "action": "MEMBER_ROLE_UPDATED",
  "resource_type": "ORGANIZATION_MEMBERSHIP",
  "resource_id": "membership-uuid",
  "request_id": "request-uuid",
  "before_values": {
    "role": "CONTRIBUTOR"
  },
  "after_values": {
    "role": "ARCHIVE_MANAGER"
  },
  "metadata": {
    "ip_address": "192.168.1.100",
    "user_agent": "Mozilla/5.0...",
    "timestamp": "2026-11-28T10:30:00Z"
  },
  "created_at": "2026-11-28T10:30:00Z"
}
```

## Audit Logging Implementation

### Service Implementation

```java
@Service
public class AuditService {
    
    private final AuditLogRepository auditLogRepository;
    
    public void logAuditEvent(AuditLogEvent event) {
        var auditLog = AuditLog.builder()
            .actorUserId(event.getActorUserId())
            .organizationId(event.getOrganizationId())
            .action(event.getAction().name())
            .resourceType(event.getResourceType().name())
            .resourceId(event.getResourceId())
            .requestId(event.getRequestId())
            .beforeValues(event.getBeforeValues())
            .afterValues(event.getAfterValues())
            .metadata(event.getMetadata())
            .build();
        
        auditLogRepository.save(auditLog);
    }
}
```

### Event Enum

```java
public enum AuditAction {
    ORGANIZATION_CREATED,
    ORGANIZATION_UPDATED,
    MEMBER_INVITED,
    MEMBER_JOINED,
    MEMBER_ROLE_UPDATED,
    MEMBER_SUSPENDED,
    MEMBER_REMOVED,
    INVITATION_REVOKED
}

public enum ResourceType {
    ORGANIZATION,
    ORGANIZATION_MEMBERSHIP,
    ORGANIZATION_INVITATION,
    SECURITY,
    COLLECTION,
    RECORD
}
```

## Audit Event Examples

### Organization Creation

```json
{
  "action": "ORGANIZATION_CREATED",
  "resource_type": "ORGANIZATION",
  "resource_id": "organization-uuid",
  "after_values": {
    "name": "Chhattisgarh Cultural Heritage Society",
    "slug": "chhattisgarh-cultural-heritage",
    "description": "Preserving regional cultural heritage"
  }
}
```

### Member Role Update

```json
{
  "action": "MEMBER_ROLE_UPDATED",
  "resource_type": "ORGANIZATION_MEMBERSHIP",
  "resource_id": "membership-uuid",
  "before_values": {
    "role": "CONTRIBUTOR"
  },
  "after_values": {
    "role": "ARCHIVE_MANAGER"
  }
}
```

### Access Denied

```json
{
  "action": "ACCESS_DENIED",
  "resource_type": "SECURITY",
  "before_values": {
    "user": "user-uuid",
    "organization": "organization-uuid",
    "permission": "ORGANIZATION_MANAGE_MEMBERS"
  }
}
```

## Audit Log Access

### Admin Query Endpoints (Archive & Governance)

```http
# Get audit logs for organization
GET /api/v1/admin/organizations/{id}/audit-logs

# Get audit logs for user
GET /api/v1/admin/users/{id}/audit-logs

# Get audit logs by action type
GET /api/v1/admin/audit-logs?action=MEMBER_ROLE_UPDATED
```

## Security Considerations

### 1. Immutability
- Audit logs should never be modified or deleted
- Soft delete only (mark as deleted, keep record)

### 2. Access Control
- Only administrators can view audit logs
- Audit log access itself is logged

### 3. Storage
- Long-term retention (minimum 7 years for compliance)
- Encrypted storage
- Backup and recovery procedures

### 4. Privacy
- Do not store sensitive data (passwords, raw tokens)
- Mask PII where appropriate
- Retention policies

## Testing

### Audit Log Test

```java
@Test
void createOrganizationLogsAuditEvent() {
    var before = Map.of("name", "Old Name");
    var after = Map.of("name", "New Name");
    
    service.updateOrganization(orgId, userId, 
        new UpdateOrganizationRequest("New Name", null));
    
    verify(auditLogRepository).save(argThat(log -> 
        log.getAction().equals("ORGANIZATION_UPDATED") &&
        log.getBeforeValues().equals(before) &&
        log.getAfterValues().equals(after)
    ));
}
```

### Integration Test

```java
@Test
void memberRoleUpdateIsAudited() {
    var memberId = createMembership();
    
    mockMvc.perform(patch("/api/v1/organizations/{org}/members/{member}", 
            orgId, memberId)
        .contentType(APPLICATION_JSON)
        .content("{\"roleName\":\"ARCHIVE_MANAGER\"}"))
        .andExpect(status().isOk());
    
    verify(auditLogRepository).save(argThat(log -> 
        log.getAction().equals("MEMBER_ROLE_UPDATED")
    ));
}
```

## Compliance

### GDPR Requirements

- Right to access audit data
- Right to erasure (anonymize audit entries)
- Data portability

### SOC 2 Requirements

- Audit trail for all administrative actions
- Access control monitoring
- Security event monitoring

### HIPAA Requirements (Future)

- Audit trail for PHI access
- Access logging and monitoring
- Breach notification logging