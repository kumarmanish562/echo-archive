# Authorization Model

## Overview

EchoArchive uses a hybrid authorization model combining Role-Based Access Control (RBAC) with Resource-Level Permissions.

## Authorization Layers

```
┌─────────────────────────────────────────────────────────────┐
│                    Layer 1: JWT Validation                   │
│  - Signature validation                                      │
│  - Issuer validation                                         │
│  - Audience validation                                       │
│  - Expiration validation                                     │
└─────────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────────┐
│               Layer 2: Authentication                        │
│  - User profile loaded from database                        │
│  - User status checked (ACTIVE vs SUSPENDED)               │
└─────────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────────┐
│             Layer 3: Organization Authorization              │
│  - User is member of requested organization?                │
│  - Membership is ACTIVE?                                     │
│  - Organization is ACTIVE?                                   │
└─────────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────────┐
│             Layer 4: Role-Based Permissions                  │
│  - Does user's role have required permission?               │
│  - Permission check for operation type                       │
└─────────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────────┐
│           Layer 5: Resource-Level Permissions                │
│  - Does user have specific collection permission?           │
│  - Visibility rules applied                                  │
└─────────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────────┐
│              Layer 6: Business Logic                         │
│  - Cultural access restrictions                              │
│  - Copyright restrictions                                    │
│  - Legal compliance                                          │
└─────────────────────────────────────────────────────────────┘
```

## Permission Hierarchy

### Permission Levels

1. **Platform Permissions** - System-wide access
2. **Organization Permissions** - Organization-level access
3. **Collection Permissions** - Collection-specific access
4. **Record Permissions** - Individual record access (Archive module)

### Permission Codes

| Code | Description |
|------|-------------|
| COLLECTION_VIEW | View collection |
| COLLECTION_CREATE | Create records in collection |
| COLLECTION_UPDATE | Update records |
| COLLECTION_DELETE | Delete records |
| COLLECTION_MANAGE_MEMBERS | Manage collection access |
| COLLECTION_SUBMIT_RECORD | Submit new records |
| COLLECTION_REVIEW_RECORD | Review submitted records |
| COLLECTION_PUBLISH_RECORD | Publish records |
| ORGANIZATION_MANAGE_MEMBERS | Manage organization members |
| ORGANIZATION_MANAGE_SETTINGS | Manage organization settings |
| ORGANIZATION_VIEW | View organization details |

## Role-Permission Matrix

### Platform Roles

| Role | Permissions |
|------|-------------|
| PLATFORM_ADMIN | All permissions |
| PLATFORM_SUPPORT | ORGANIZATION_VIEW, audit access |
| PUBLIC_USER | No application permissions |

### Organization Roles

| Role | Permissions |
|------|-------------|
| OWNER | All permissions (including role management) |
| ORG_ADMIN | Member management, settings, all collections |
| ARCHIVE_MANAGER | Archive operations, review records |
| RESEARCHER | View permitted collections, submit records |
| CONTRIBUTOR | Submit records to permitted collections |
| COMMUNITY_REVIEWER | Review assigned submissions |

## Authorization Decision Algorithm

```java
public boolean isAuthorized(UUID userId, UUID orgId, String permission) {
    // Layer 1-2: Authentication
    if (!isUserAuthenticated(userId)) {
        return false;
    }
    if (!isUserActive(userId)) {
        return false;
    }
    
    // Layer 3: Organization
    var membership = getMembership(orgId, userId);
    if (membership == null) {
        return false;
    }
    if (membership.getStatus() != ACTIVE) {
        return false;
    }
    
    // Layer 4: Role
    var role = getRole(membership.getRoleId());
    var permissions = getRolePermissions(role.getId());
    if (!permissions.contains(permission)) {
        return false;
    }
    
    // Layer 5: Resource (collection-level)
    if (!hasResourcePermission(orgId, userId, permission)) {
        return false;
    }
    
    return true;
}
```

## WebMvc Configuration

```java
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
            .allowedOrigins("http://localhost:5173")
            .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
            .allowedHeaders("*")
            .allowCredentials(true)
            .maxAge(3600);
    }
}