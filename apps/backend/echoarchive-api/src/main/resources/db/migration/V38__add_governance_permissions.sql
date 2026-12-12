-- EchoArchive Production Security, Performance, Reliability & Governance
-- Database Migration V38: Cultural Privacy, Consent, Lifecycle, Recovery & Backup Permissions

INSERT INTO permissions (id, name, code, description, created_at) VALUES
    (gen_random_uuid(), 'Manage Cultural Rights Policies', 'governance.rights.manage', 'Configure independent visibility, media, translation, AI, and export rights', NOW()),
    (gen_random_uuid(), 'Manage Consent Records', 'governance.consent.manage', 'Record, inspect, and revoke traceable consent agreements', NOW()),
    (gen_random_uuid(), 'Review Cultural Restriction Requests', 'governance.restriction.review', 'Review community restriction concerns and update visibility/AI policies', NOW()),
    (gen_random_uuid(), 'Export Own Personal Data', 'governance.privacy.export_self', 'Generate personal data export covering profile and authored contributions', NOW()),
    (gen_random_uuid(), 'Request Account Deletion', 'governance.privacy.deletion_request', 'Submit personal deletion request preserving institutional archive heritage', NOW()),
    (gen_random_uuid(), 'Review Data Deletion Requests', 'governance.privacy.deletion_review', 'Review and execute retention/anonymization decisions safely', NOW()),
    (gen_random_uuid(), 'Recover Dead-Letter & Stalled Jobs', 'governance.jobs.recover', 'Inspect worker heartbeats, resolve dead-letters, and recover stuck leases', NOW()),
    (gen_random_uuid(), 'Verify Database Backups', 'governance.backup.verify', 'Run and audit isolated backup restore and RPO/RTO verifications', NOW()),
    (gen_random_uuid(), 'Read Security & Privacy Audit State', 'governance.security.audit', 'View data classification inventory and security posture summary', NOW())
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'PLATFORM_ADMIN'
  AND p.code LIKE 'governance.%'
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('OWNER', 'ORG_ADMIN')
  AND p.code IN (
      'governance.rights.manage',
      'governance.consent.manage',
      'governance.restriction.review',
      'governance.privacy.export_self',
      'governance.privacy.deletion_request',
      'governance.privacy.deletion_review',
      'governance.security.audit'
  )
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('ARCHIVE_MANAGER', 'COMMUNITY_REVIEWER')
  AND p.code IN (
      'governance.rights.manage',
      'governance.consent.manage',
      'governance.restriction.review',
      'governance.privacy.export_self',
      'governance.privacy.deletion_request'
  )
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('RESEARCHER', 'CONTRIBUTOR', 'PUBLIC_USER')
  AND p.code IN (
      'governance.privacy.export_self',
      'governance.privacy.deletion_request'
  )
ON CONFLICT DO NOTHING;
