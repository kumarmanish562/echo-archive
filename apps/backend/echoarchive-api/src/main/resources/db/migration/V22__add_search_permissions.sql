-- EchoArchive Phase 09 - Semantic Search, Knowledge Indexing & Intelligent Discovery
-- Database Migration V22: Search Administration & Policy Permissions

INSERT INTO permissions (id, name, code, description, created_at) VALUES
    (gen_random_uuid(), 'Manage Search Index', 'SEARCH_INDEX_ADMIN', 'Trigger re-indexing, manage search index versions, and inspect indexing jobs', NOW()),
    (gen_random_uuid(), 'Manage Search Policies', 'SEARCH_POLICY_MANAGE', 'Configure cultural rights and AI indexing eligibility policies', NOW()),
    (gen_random_uuid(), 'Evaluate Search Quality', 'SEARCH_EVALUATE', 'Run search quality benchmark evaluations', NOW())
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r, permissions p
WHERE r.code IN ('PLATFORM_ADMIN', 'OWNER', 'ORG_ADMIN')
  AND p.code IN ('SEARCH_INDEX_ADMIN', 'SEARCH_POLICY_MANAGE', 'SEARCH_EVALUATE')
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r, permissions p
WHERE r.code = 'ARCHIVE_MANAGER'
  AND p.code IN ('SEARCH_POLICY_MANAGE', 'SEARCH_EVALUATE')
ON CONFLICT DO NOTHING;
