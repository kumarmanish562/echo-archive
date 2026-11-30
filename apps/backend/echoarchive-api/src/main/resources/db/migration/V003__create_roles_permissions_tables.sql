-- EchoArchive Phase 03 - Identity & Access Management
-- Database Migration V003: Create Roles and Permissions Tables

-- Roles table - supports both platform and organization roles
CREATE TABLE roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL,
    code VARCHAR(50) UNIQUE NOT NULL,
    scope VARCHAR(20) NOT NULL DEFAULT 'ORGANIZATION',
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Permissions table
CREATE TABLE permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL,
    code VARCHAR(50) UNIQUE NOT NULL,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Role-permissions mapping table
CREATE TABLE role_permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE(role_id, permission_id)
);

-- Platform roles (insert default platform roles)
INSERT INTO roles (id, name, code, scope, description, created_at) VALUES
    (gen_random_uuid(), 'Platform Administrator', 'PLATFORM_ADMIN', 'PLATFORM', 'Platform-wide administrative access', NOW()),
    (gen_random_uuid(), 'Platform Support', 'PLATFORM_SUPPORT', 'PLATFORM', 'Platform support and diagnostics', NOW()),
    (gen_random_uuid(), 'Public User', 'PUBLIC_USER', 'PLATFORM', 'Basic authenticated public access', NOW())
ON CONFLICT (code) DO NOTHING;

-- Organization roles (insert default organization roles)
INSERT INTO roles (id, name, code, scope, description, created_at) VALUES
    (gen_random_uuid(), 'Owner', 'OWNER', 'ORGANIZATION', 'Full organization administration', NOW()),
    (gen_random_uuid(), 'Administrator', 'ORG_ADMIN', 'ORGANIZATION', 'Manage organization settings and members', NOW()),
    (gen_random_uuid(), 'Archive Manager', 'ARCHIVE_MANAGER', 'ORGANIZATION', 'Manage archival operations', NOW()),
    (gen_random_uuid(), 'Researcher', 'RESEARCHER', 'ORGANIZATION', 'Access permitted research materials', NOW()),
    (gen_random_uuid(), 'Contributor', 'CONTRIBUTOR', 'ORGANIZATION', 'Submit and manage own permitted contributions', NOW()),
    (gen_random_uuid(), 'Community Reviewer', 'COMMUNITY_REVIEWER', 'ORGANIZATION', 'Review assigned submissions', NOW())
ON CONFLICT (code) DO NOTHING;

-- Permissions (insert default permissions)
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
    (gen_random_uuid(), 'View Organization', 'ORGANIZATION_VIEW', 'View organization details', NOW())
ON CONFLICT (code) DO NOTHING;

-- Assign permissions to roles
-- PLATFORM_ADMIN gets all permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r, permissions p
WHERE r.code = 'PLATFORM_ADMIN'
ON CONFLICT DO NOTHING;

-- PLATFORM_SUPPORT gets limited permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r, permissions p
WHERE r.code = 'PLATFORM_SUPPORT'
  AND p.code IN ('ORGANIZATION_VIEW')
ON CONFLICT DO NOTHING;

-- OWNER gets all organization permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r, permissions p
WHERE r.code = 'OWNER'
  AND p.code IN (
    'COLLECTION_VIEW', 'COLLECTION_CREATE', 'COLLECTION_UPDATE', 'COLLECTION_DELETE',
    'COLLECTION_MANAGE_MEMBERS', 'COLLECTION_SUBMIT_RECORD', 'COLLECTION_REVIEW_RECORD',
    'COLLECTION_PUBLISH_RECORD', 'ORGANIZATION_MANAGE_MEMBERS', 'ORGANIZATION_MANAGE_SETTINGS',
    'ORGANIZATION_VIEW'
  )
ON CONFLICT DO NOTHING;

-- ORG_ADMIN gets manage permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r, permissions p
WHERE r.code = 'ORG_ADMIN'
  AND p.code IN (
    'COLLECTION_VIEW', 'COLLECTION_UPDATE', 'COLLECTION_SUBMIT_RECORD',
    'ORGANIZATION_MANAGE_MEMBERS', 'ORGANIZATION_MANAGE_SETTINGS', 'ORGANIZATION_VIEW'
  )
ON CONFLICT DO NOTHING;

-- ARCHIVE_MANAGER gets archive permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r, permissions p
WHERE r.code = 'ARCHIVE_MANAGER'
  AND p.code IN (
    'COLLECTION_VIEW', 'COLLECTION_UPDATE', 'COLLECTION_SUBMIT_RECORD',
    'COLLECTION_REVIEW_RECORD', 'ORGANIZATION_VIEW'
  )
ON CONFLICT DO NOTHING;

-- RESEARCHER gets view permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r, permissions p
WHERE r.code = 'RESEARCHER'
  AND p.code IN ('COLLECTION_VIEW', 'ORGANIZATION_VIEW')
ON CONFLICT DO NOTHING;

-- CONTRIBUTOR gets submit permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r, permissions p
WHERE r.code = 'CONTRIBUTOR'
  AND p.code IN ('COLLECTION_VIEW', 'COLLECTION_SUBMIT_RECORD', 'ORGANIZATION_VIEW')
ON CONFLICT DO NOTHING;

-- COMMUNITY_REVIEWER gets review permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r, permissions p
WHERE r.code = 'COMMUNITY_REVIEWER'
  AND p.code IN ('COLLECTION_VIEW', 'COLLECTION_REVIEW_RECORD', 'ORGANIZATION_VIEW')
ON CONFLICT DO NOTHING;

-- Comment on purpose
COMMENT ON TABLE roles IS 'Platform and organization roles';
COMMENT ON TABLE permissions IS 'Supported application permissions';
COMMENT ON TABLE role_permissions IS 'Role-to-permission mapping';