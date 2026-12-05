-- EchoArchive Phase 10 - AI-Powered Cultural Discovery & RAG
-- Database Migration V25: AI Assistant & Governance Permissions

INSERT INTO permissions (id, name, code, description, created_at) VALUES
    (gen_random_uuid(), 'Use AI Cultural Discovery', 'AI_RESEARCH_USE', 'Create conversations and ask grounded questions via EchoArchive AI', NOW()),
    (gen_random_uuid(), 'View AI Operational Health', 'AI_ADMIN_VIEW', 'Inspect AI provider health, safe configuration, and operational metrics', NOW()),
    (gen_random_uuid(), 'Run AI Evaluations', 'AI_EVALUATE', 'Trigger and view AI RAG groundedness and citation quality evaluations', NOW())
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r, permissions p
WHERE r.code IN ('PLATFORM_ADMIN', 'OWNER', 'ORG_ADMIN')
  AND p.code IN ('AI_RESEARCH_USE', 'AI_ADMIN_VIEW', 'AI_EVALUATE')
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r, permissions p
WHERE r.code IN ('ARCHIVE_MANAGER', 'RESEARCHER', 'COMMUNITY_REVIEWER', 'CONTRIBUTOR')
  AND p.code IN ('AI_RESEARCH_USE')
ON CONFLICT DO NOTHING;
