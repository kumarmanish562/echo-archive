-- EchoArchive Phase 04 - Archive & Collection Management
-- Database Migration V06: Create Archive Categories Table

CREATE TABLE archive_categories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Seed initial archive categories
INSERT INTO archive_categories (id, code, name, description, active, sort_order, created_at) VALUES
    (gen_random_uuid(), 'PHOTOGRAPH', 'Photograph', 'Historical or cultural photographs', true, 1, NOW()),
    (gen_random_uuid(), 'DOCUMENT', 'Document', 'Letters, reports and written documents', true, 2, NOW()),
    (gen_random_uuid(), 'MANUSCRIPT', 'Manuscript', 'Handwritten historical manuscripts', true, 3, NOW()),
    (gen_random_uuid(), 'ORAL_HISTORY', 'Oral History', 'Spoken memories, interviews and oral narratives', true, 4, NOW()),
    (gen_random_uuid(), 'AUDIO_RECORDING', 'Audio Recording', 'Songs, performances and recordings', true, 5, NOW()),
    (gen_random_uuid(), 'VIDEO', 'Video', 'Video recordings', true, 6, NOW()),
    (gen_random_uuid(), 'ARTIFACT', 'Artifact', 'Physical cultural objects', true, 7, NOW()),
    (gen_random_uuid(), 'CULTURAL_PRACTICE', 'Cultural Practice', 'Traditions, rituals and practices', true, 8, NOW()),
    (gen_random_uuid(), 'FOLKLORE', 'Folklore', 'Folktales, legends and oral traditions', true, 9, NOW()),
    (gen_random_uuid(), 'OTHER', 'Other', 'Other cultural materials', true, 99, NOW())
ON CONFLICT (code) DO NOTHING;

-- Comment on purpose
COMMENT ON TABLE archive_categories IS 'Category taxonomy for archive records';