# Database Schema

## Overview

PostgreSQL schema for Identity & Access Management in Phase 03.

## Tables

### users

```sql
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    display_name VARCHAR(150),
    email VARCHAR(255) UNIQUE NOT NULL,
    preferred_language VARCHAR(20) DEFAULT 'en',
    status VARCHAR(30) NOT NULL DEFAULT 'REGISTERED',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_login_at TIMESTAMPTZ
);
```

**Indexes:**
- `idx_users_email` on email
- `idx_users_status` on status

### user_identities

```sql
CREATE TABLE user_identities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    provider VARCHAR(50) NOT NULL,
    provider_subject VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE(provider, provider_subject)
);
```

**Indexes:**
- `idx_user_identities_user_id` on user_id
- `idx_user_identities_provider_subject` on (provider, provider_subject)

### organizations

```sql
CREATE TABLE organizations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(200) NOT NULL,
    slug VARCHAR(150) UNIQUE NOT NULL,
    description TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
```

**Indexes:**
- `idx_organizations_slug` on slug
- `idx_organizations_status` on status
- `idx_organizations_created_by` on created_by

### organization_memberships

```sql
CREATE TABLE organization_memberships (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id UUID NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    joined_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE(organization_id, user_id)
);
```

**Indexes:**
- `idx_organization_memberships_organization_id` on organization_id
- `idx_organization_memberships_user_id` on user_id
- `idx_organization_memberships_status` on status

### organization_invitations

```sql
CREATE TABLE organization_invitations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    invited_email VARCHAR(255) NOT NULL,
    role_id UUID NOT NULL,
    token_hash VARCHAR(255) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    expires_at TIMESTAMPTZ NOT NULL,
    accepted_by UUID REFERENCES users(id),
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
```

**Indexes:**
- `idx_organization_invitations_token_hash` on token_hash
- `idx_organization_invitations_expires_at` on expires_at
- `idx_organization_invitations_status` on status
- `idx_organization_invitations_organization_id` on organization_id

### roles

```sql
CREATE TABLE roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL,
    code VARCHAR(50) UNIQUE NOT NULL,
    scope VARCHAR(20) NOT NULL DEFAULT 'ORGANIZATION',
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
```

### permissions

```sql
CREATE TABLE permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL,
    code VARCHAR(50) UNIQUE NOT NULL,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
```

### role_permissions

```sql
CREATE TABLE role_permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE(role_id, permission_id)
);
```

**Indexes:**
- `idx_role_permissions_role_id` on role_id
- `idx_role_permissions_permission_id` on permission_id

### collection_permissions

```sql
CREATE TABLE collection_permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    collection_id UUID NOT NULL,
    principal_type VARCHAR(30) NOT NULL,
    principal_id UUID NOT NULL,
    permission VARCHAR(60) NOT NULL,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
```

**Indexes:**
- `idx_collection_permissions_collection_id` on collection_id
- `idx_collection_permissions_principal` on (principal_type, principal_id)
- `idx_collection_permissions_permission` on permission

### audit_logs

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

**Indexes:**
- `idx_audit_logs_actor_user_id` on actor_user_id
- `idx_audit_logs_organization_id` on organization_id
- `idx_audit_logs_action` on action
- `idx_audit_logs_resource_type` on resource_type
- `idx_audit_logs_created_at` on created_at
- `idx_audit_logs_request_id` on request_id

## Sample Data

### Platform Roles

```sql
INSERT INTO roles (id, name, code, scope, description, created_at) VALUES
    (gen_random_uuid(), 'Platform Administrator', 'PLATFORM_ADMIN', 'PLATFORM', 'Platform-wide administrative access', NOW()),
    (gen_random_uuid(), 'Platform Support', 'PLATFORM_SUPPORT', 'PLATFORM', 'Platform support and diagnostics', NOW()),
    (gen_random_uuid(), 'Public User', 'PUBLIC_USER', 'PLATFORM', 'Basic authenticated public access', NOW());
```

### Organization Roles

```sql
INSERT INTO roles (id, name, code, scope, description, created_at) VALUES
    (gen_random_uuid(), 'Owner', 'OWNER', 'ORGANIZATION', 'Full organization administration', NOW()),
    (gen_random_uuid(), 'Administrator', 'ORG_ADMIN', 'ORGANIZATION', 'Manage organization settings and members', NOW()),
    (gen_random_uuid(), 'Archive Manager', 'ARCHIVE_MANAGER', 'ORGANIZATION', 'Manage archival operations', NOW()),
    (gen_random_uuid(), 'Researcher', 'RESEARCHER', 'ORGANIZATION', 'Access permitted research materials', NOW()),
    (gen_random_uuid(), 'Contributor', 'CONTRIBUTOR', 'ORGANIZATION', 'Submit and manage own permitted contributions', NOW()),
    (gen_random_uuid(), 'Community Reviewer', 'COMMUNITY_REVIEWER', 'ORGANIZATION', 'Review assigned submissions', NOW());
```

### Permissions

```sql
INSERT INTO permissions (id, name, code, description, created_at) VALUES
    (gen_random_uuid(), 'View Collection', 'COLLECTION_VIEW', 'Read access to a collection', NOW()),
    (gen_random_uuid(), 'Create Collection', 'COLLECTION_CREATE', 'Create new collections', NOW()),
    (gen_random_uuid(), 'Update Collection', 'COLLECTION_UPDATE', 'Modify collection metadata', NOW()),
    (gen_random_uuid(), 'Delete Collection', 'COLLECTION_DELETE', 'Delete collections', NOW()),
    (gen_random_uuid(), 'Manage Collection Members', 'COLLECTION_MANAGE_MEMBERS', 'Manage collection member access', NOW()),
    (gen_random_uuid(), 'Submit Record', 'COLLECTION_SUBMIT_RECORD', 'Submit archive records to collection', NOW()),
    (gen_random_uuid(), 'Review Record', 'COLLECTION_REVIEW_RECORD', 'Review submitted records', NOW()),
    (gen_random_uuid(), 'Publish Record', 'COLLECTION_PUBLISH_RECORD', 'Publish records to public', NOW()),
    (gen_random_uuid(), 'Manage Organization Members', 'ORGANIZATION_MANAGE_MEMBERS', 'Manage organization membership', NOW()),
    (gen_random_uuid(), 'Manage Organization Settings', 'ORGANIZATION_MANAGE_SETTINGS', 'Manage organization settings', NOW()),
    (gen_random_uuid(), 'View Organization', 'ORGANIZATION_VIEW', 'View organization details', NOW());
```