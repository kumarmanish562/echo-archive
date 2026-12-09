-- EchoArchive Advanced AI Intelligence & Personalized Cultural Discovery
-- Database Migration V33: Granular Discovery Intelligence, Knowledge Graph & Research Pathway Permissions

INSERT INTO permissions (id, name, code, description, created_at) VALUES
    (gen_random_uuid(), 'Read Discovery Recommendations', 'discovery_intelligence.recommendation.read', 'View personalized and contextual cultural heritage recommendations', NOW()),
    (gen_random_uuid(), 'Manage Discovery Profile', 'discovery_intelligence.profile.manage', 'Manage personal discovery interests, preferred languages, and personalization opt-out settings', NOW()),
    (gen_random_uuid(), 'Submit Recommendation Feedback', 'discovery_intelligence.feedback.submit', 'Submit structured relevance and evidence feedback on recommendations', NOW()),
    (gen_random_uuid(), 'Explore Knowledge Graph', 'discovery_intelligence.graph.read', 'Traverse authorized evidence-backed cultural heritage relationships and knowledge nodes', NOW()),
    (gen_random_uuid(), 'Propose Knowledge Relationship', 'discovery_intelligence.relationship.propose', 'Propose new evidence-backed cultural heritage relationships for expert review', NOW()),
    (gen_random_uuid(), 'Review Knowledge Relationship', 'discovery_intelligence.relationship.review', 'Review, approve, contest, request evidence for, or reject proposed relationships', NOW()),
    (gen_random_uuid(), 'Manage Research Pathways', 'discovery_intelligence.pathway.manage', 'Create, save, and export research pathways across authorized heritage records', NOW()),
    (gen_random_uuid(), 'Administer Ranking Policies', 'discovery_intelligence.admin.manage', 'Configure recommendation ranking weights and AI discovery intelligence policies', NOW())
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'PLATFORM_ADMIN'
  AND p.code LIKE 'discovery_intelligence.%'
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('OWNER', 'ORG_ADMIN', 'ARCHIVE_MANAGER', 'COMMUNITY_REVIEWER')
  AND p.code IN (
      'discovery_intelligence.recommendation.read',
      'discovery_intelligence.profile.manage',
      'discovery_intelligence.feedback.submit',
      'discovery_intelligence.graph.read',
      'discovery_intelligence.relationship.propose',
      'discovery_intelligence.relationship.review',
      'discovery_intelligence.pathway.manage'
  )
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('RESEARCHER', 'CONTRIBUTOR')
  AND p.code IN (
      'discovery_intelligence.recommendation.read',
      'discovery_intelligence.profile.manage',
      'discovery_intelligence.feedback.submit',
      'discovery_intelligence.graph.read',
      'discovery_intelligence.relationship.propose',
      'discovery_intelligence.pathway.manage'
  )
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('PUBLIC_USER', 'MODERATOR', 'PLATFORM_SUPPORT')
  AND p.code IN (
      'discovery_intelligence.recommendation.read',
      'discovery_intelligence.graph.read',
      'discovery_intelligence.feedback.submit'
  )
ON CONFLICT DO NOTHING;
