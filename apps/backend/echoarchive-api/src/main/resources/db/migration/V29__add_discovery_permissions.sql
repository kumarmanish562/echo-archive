-- EchoArchive Cultural Timeline & Geospatial Discovery
-- Database Migration V29: Discovery, Geographic Privacy, and Relationship Review Permissions

INSERT INTO permissions (id, name, code, description, created_at) VALUES
    (gen_random_uuid(), 'Browse Cultural Discovery', 'discovery.view', 'Browse maps, regions, historical timelines, and authorized relationships', NOW()),
    (gen_random_uuid(), 'Manage Geographic Metadata', 'discovery.location.manage', 'Create and associate reviewed geographic locations for archive records', NOW()),
    (gen_random_uuid(), 'Manage Geographic Disclosure Policies', 'discovery.policy.manage', 'Approve and update location visibility and generalization policies', NOW()),
    (gen_random_uuid(), 'Manage Temporal Metadata', 'discovery.temporal.manage', 'Create and associate historical events and temporal ranges', NOW()),
    (gen_random_uuid(), 'Propose Cultural Relationships', 'discovery.relationship.propose', 'Propose evidence-backed cultural relationships between records', NOW()),
    (gen_random_uuid(), 'Review Cultural Relationships', 'discovery.relationship.review', 'Review and verify proposed cultural relationships', NOW()),
    (gen_random_uuid(), 'Manage Saved Discovery Views', 'discovery.saved_view.manage', 'Create, update, and delete personal saved map/timeline views', NOW())
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('PLATFORM_ADMIN', 'OWNER', 'ORG_ADMIN', 'ARCHIVE_MANAGER')
  AND p.code LIKE 'discovery.%'
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('COMMUNITY_REVIEWER')
  AND p.code IN (
      'discovery.view',
      'discovery.relationship.propose',
      'discovery.relationship.review',
      'discovery.saved_view.manage'
  )
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('RESEARCHER', 'CONTRIBUTOR', 'MODERATOR', 'PUBLIC_USER')
  AND p.code IN (
      'discovery.view',
      'discovery.relationship.propose',
      'discovery.saved_view.manage'
  )
ON CONFLICT DO NOTHING;
