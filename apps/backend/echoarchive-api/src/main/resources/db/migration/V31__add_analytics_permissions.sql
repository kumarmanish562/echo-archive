-- EchoArchive Analytics, Insights & Impact Measurement
-- Database Migration V31: Granular Analytics & Export Permissions

INSERT INTO permissions (id, name, code, description, created_at) VALUES
    (gen_random_uuid(), 'Read Platform Analytics', 'analytics.platform.read', 'View platform-wide preservation and operational analytics', NOW()),
    (gen_random_uuid(), 'Read Organization Analytics', 'analytics.organization.read', 'View full analytics for active organization membership', NOW()),
    (gen_random_uuid(), 'Read Collection Analytics', 'analytics.collection.read', 'View collection-level preservation analytics', NOW()),
    (gen_random_uuid(), 'Read Community Analytics', 'analytics.community.read', 'View community contribution and review metrics', NOW()),
    (gen_random_uuid(), 'Read Discovery Analytics', 'analytics.discovery.read', 'View search and AI discovery quality metrics', NOW()),
    (gen_random_uuid(), 'Read Research Analytics', 'analytics.research.read', 'View research engagement and discovery patterns', NOW()),
    (gen_random_uuid(), 'Export Analytics Reports', 'analytics.export', 'Generate and download CSV and PDF analytics reports', NOW()),
    (gen_random_uuid(), 'Read Public Analytics', 'analytics.public.read', 'View approved public aggregate heritage preservation statistics', NOW()),
    (gen_random_uuid(), 'Run Analytics Aggregations', 'analytics.admin.aggregate', 'Trigger and retry scheduled analytics snapshot aggregations', NOW())
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'PLATFORM_ADMIN'
  AND p.code LIKE 'analytics.%'
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('OWNER', 'ORG_ADMIN', 'ARCHIVE_MANAGER')
  AND p.code IN (
      'analytics.organization.read',
      'analytics.collection.read',
      'analytics.community.read',
      'analytics.discovery.read',
      'analytics.research.read',
      'analytics.export',
      'analytics.public.read'
  )
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('RESEARCHER', 'COMMUNITY_REVIEWER', 'MODERATOR')
  AND p.code IN (
      'analytics.community.read',
      'analytics.discovery.read',
      'analytics.research.read',
      'analytics.public.read'
  )
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('CONTRIBUTOR', 'PUBLIC_USER', 'PLATFORM_SUPPORT')
  AND p.code IN ('analytics.public.read')
ON CONFLICT DO NOTHING;
