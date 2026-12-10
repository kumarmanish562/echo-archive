-- EchoArchive Institutional Collaboration, Interoperability & External Integrations
-- Database Migration V35: Widen permission codes safely and seed granular interoperability permissions

ALTER TABLE permissions
    ALTER COLUMN code TYPE VARCHAR(100);

INSERT INTO permissions (id, name, code, description, created_at) VALUES
    (gen_random_uuid(), 'Read Institutional Workspaces', 'integration.organization.read', 'View institutional profiles and integration memberships', NOW()),
    (gen_random_uuid(), 'Manage Institutional Workspaces', 'integration.organization.manage', 'Create and update institutional workspaces and members', NOW()),
    (gen_random_uuid(), 'Create Integration Connections', 'integration.connection.create', 'Register external OAI-PMH, IIIF, and REST repository connections', NOW()),
    (gen_random_uuid(), 'Update Integration Connections', 'integration.connection.update', 'Modify external repository settings and rotate credentials', NOW()),
    (gen_random_uuid(), 'Delete Integration Connections', 'integration.connection.delete', 'Disable or remove external repository connections', NOW()),
    (gen_random_uuid(), 'Test Integration Connections', 'integration.connection.test', 'Execute SSRF-validated connectivity and capability checks', NOW()),
    (gen_random_uuid(), 'Execute Repository Harvests', 'integration.harvest.execute', 'Trigger OAI-PMH or REST metadata harvesting and incremental syncs', NOW()),
    (gen_random_uuid(), 'Read Harvest Status', 'integration.harvest.read', 'Monitor harvest jobs, checkpoints, and discovered external records', NOW()),
    (gen_random_uuid(), 'Retry Harvest Jobs', 'integration.harvest.retry', 'Retry paused or failed harvest jobs from saved checkpoints', NOW()),
    (gen_random_uuid(), 'Preview External Imports', 'integration.import.preview', 'Preview mapped metadata, duplicate checks, and rights before import', NOW()),
    (gen_random_uuid(), 'Execute External Imports', 'integration.import.execute', 'Queue discovered external metadata into controlled import review', NOW()),
    (gen_random_uuid(), 'Review External Imports', 'integration.import.review', 'Approve or reject external metadata imports and sync conflicts', NOW()),
    (gen_random_uuid(), 'Create Metadata Exports', 'integration.export.create', 'Generate authorized Dublin Core XML, JSON, JSON-LD, and CSV exports', NOW()),
    (gen_random_uuid(), 'Download Metadata Exports', 'integration.export.download', 'Download generated metadata exports before expiration', NOW()),
    (gen_random_uuid(), 'Manage Metadata Mappings', 'integration.metadata.mapping.manage', 'Configure institutional field mapping rules and transforms', NOW()),
    (gen_random_uuid(), 'Manage Integration API Keys', 'integration.api_key.manage', 'Issue, inspect, and revoke scoped institutional API keys', NOW()),
    (gen_random_uuid(), 'Read Integration Audit Logs', 'integration.audit.read', 'Inspect integration activity audit history', NOW())
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'PLATFORM_ADMIN'
  AND p.code LIKE 'integration.%'
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('OWNER', 'ORG_ADMIN')
  AND p.code LIKE 'integration.%'
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'ARCHIVE_MANAGER'
  AND p.code IN (
      'integration.organization.read',
      'integration.connection.test',
      'integration.harvest.execute',
      'integration.harvest.read',
      'integration.harvest.retry',
      'integration.import.preview',
      'integration.import.execute',
      'integration.import.review',
      'integration.export.create',
      'integration.export.download',
      'integration.metadata.mapping.manage',
      'integration.audit.read'
  )
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('RESEARCHER', 'CONTRIBUTOR', 'COMMUNITY_REVIEWER')
  AND p.code IN (
      'integration.organization.read',
      'integration.harvest.read',
      'integration.import.preview',
      'integration.import.review'
  )
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('PUBLIC_USER', 'MODERATOR', 'PLATFORM_SUPPORT')
  AND p.code IN ('integration.organization.read')
ON CONFLICT DO NOTHING;
