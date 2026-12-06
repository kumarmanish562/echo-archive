-- EchoArchive Phase 11 - Community Collaboration & Knowledge Contribution
-- Database Migration V27: Granular Community Permissions & Role Mappings

INSERT INTO roles (id, name, code, scope, description, created_at) VALUES
    (gen_random_uuid(), 'Moderator', 'MODERATOR', 'ORGANIZATION', 'Moderate community discussions, reports, and inappropriate content', NOW())
ON CONFLICT (code) DO NOTHING;

INSERT INTO permissions (id, name, code, description, created_at) VALUES
    (gen_random_uuid(), 'Read Community Discussions', 'community.discussion.read', 'Read permitted community discussions', NOW()),
    (gen_random_uuid(), 'Create Community Discussions', 'community.discussion.create', 'Create discussions and comments', NOW()),
    (gen_random_uuid(), 'Update Own Discussions', 'community.discussion.update_own', 'Edit own discussions and comments', NOW()),
    (gen_random_uuid(), 'Delete Own Discussions', 'community.discussion.delete_own', 'Soft-delete own comments/discussions', NOW()),
    (gen_random_uuid(), 'Create Annotations', 'community.annotation.create', 'Create contextual annotations on archive records', NOW()),
    (gen_random_uuid(), 'Update Own Annotations', 'community.annotation.update_own', 'Update own annotations', NOW()),
    (gen_random_uuid(), 'Create Knowledge Contributions', 'community.contribution.create', 'Propose archive improvements and corrections', NOW()),
    (gen_random_uuid(), 'Withdraw Own Contributions', 'community.contribution.withdraw_own', 'Withdraw own unreviewed knowledge contributions', NOW()),
    (gen_random_uuid(), 'Review Knowledge Contributions', 'community.contribution.review', 'Approve, reject, or request clarification on contributions', NOW()),
    (gen_random_uuid(), 'Report Content', 'community.moderation.report', 'Submit abuse or sensitivity reports', NOW()),
    (gen_random_uuid(), 'Review Moderation Reports', 'community.moderation.review', 'Inspect moderation queue', NOW()),
    (gen_random_uuid(), 'Execute Moderation Actions', 'community.moderation.action', 'Hide/remove reported content and restrict abusive users', NOW()),
    (gen_random_uuid(), 'Manage Organization Collaboration', 'community.organization.manage', 'Configure organization collaboration settings', NOW())
ON CONFLICT (code) DO NOTHING;

-- Full collaboration & governance for Platform Admin, Owner, Org Admin
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('PLATFORM_ADMIN', 'OWNER', 'ORG_ADMIN')
  AND p.code LIKE 'community.%'
ON CONFLICT DO NOTHING;

-- Archive Managers & Community Reviewers can review contributions as well as participate
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('ARCHIVE_MANAGER', 'COMMUNITY_REVIEWER')
  AND p.code IN (
      'community.discussion.read', 'community.discussion.create', 'community.discussion.update_own',
      'community.discussion.delete_own', 'community.annotation.create', 'community.annotation.update_own',
      'community.contribution.create', 'community.contribution.withdraw_own', 'community.contribution.review',
      'community.moderation.report'
  )
ON CONFLICT DO NOTHING;

-- Moderators handle reports & moderation actions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'MODERATOR'
  AND p.code IN (
      'community.discussion.read', 'community.discussion.create', 'community.discussion.update_own',
      'community.discussion.delete_own', 'community.moderation.report',
      'community.moderation.review', 'community.moderation.action'
  )
ON CONFLICT DO NOTHING;

-- Researchers & Contributors participate in discussions, annotations, contributions, and reporting
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('RESEARCHER', 'CONTRIBUTOR')
  AND p.code IN (
      'community.discussion.read', 'community.discussion.create', 'community.discussion.update_own',
      'community.discussion.delete_own', 'community.annotation.create', 'community.annotation.update_own',
      'community.contribution.create', 'community.contribution.withdraw_own', 'community.moderation.report'
  )
ON CONFLICT DO NOTHING;

-- Public authenticated visitors can read permitted discussions & report inappropriate content
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'PUBLIC_USER'
  AND p.code IN ('community.discussion.read', 'community.moderation.report')
ON CONFLICT DO NOTHING;
