-- EchoArchive Advanced AI Intelligence & Personalized Cultural Discovery
-- Database Migration V32: Knowledge Entities, Relationship Lifecycle Extensions,
-- Discovery Profiles, Configurable Ranking Models, Recommendation Runs/Feedback & Research Pathways

CREATE TABLE IF NOT EXISTS cultural_entities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    entity_type VARCHAR(40) NOT NULL CHECK (entity_type IN (
        'ARCHIVE_RECORD', 'CULTURAL_PRACTICE', 'MUSIC', 'INSTRUMENT',
        'PERSON', 'ORGANIZATION', 'LOCATION', 'HISTORICAL_EVENT',
        'LANGUAGE', 'HISTORICAL_PERIOD'
    )),
    canonical_table VARCHAR(80),
    canonical_id UUID,
    display_name VARCHAR(300) NOT NULL,
    language_code VARCHAR(20),
    dialect VARCHAR(100),
    organization_id UUID REFERENCES organizations(id) ON DELETE CASCADE,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_cultural_entities_canonical
    ON cultural_entities (entity_type, canonical_id)
    WHERE canonical_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_cultural_entities_type ON cultural_entities (entity_type);
CREATE INDEX IF NOT EXISTS idx_cultural_entities_org ON cultural_entities (organization_id);

ALTER TABLE cultural_relationships
    ALTER COLUMN source_record_id DROP NOT NULL,
    ALTER COLUMN target_record_id DROP NOT NULL;

ALTER TABLE cultural_relationships
    ADD COLUMN IF NOT EXISTS source_entity_id UUID REFERENCES cultural_entities(id) ON DELETE SET NULL,
    ADD COLUMN IF NOT EXISTS target_entity_id UUID REFERENCES cultural_entities(id) ON DELETE SET NULL,
    ADD COLUMN IF NOT EXISTS source_entity_type VARCHAR(40) NOT NULL DEFAULT 'ARCHIVE_RECORD',
    ADD COLUMN IF NOT EXISTS target_entity_type VARCHAR(40) NOT NULL DEFAULT 'ARCHIVE_RECORD',
    ADD COLUMN IF NOT EXISTS proposal_origin VARCHAR(20) NOT NULL DEFAULT 'HUMAN',
    ADD COLUMN IF NOT EXISTS confidence DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS evidence_assessment TEXT,
    ADD COLUMN IF NOT EXISTS organization_id UUID REFERENCES organizations(id) ON DELETE CASCADE;

CREATE INDEX IF NOT EXISTS idx_cultural_rel_source_entity ON cultural_relationships (source_entity_id);
CREATE INDEX IF NOT EXISTS idx_cultural_rel_target_entity ON cultural_relationships (target_entity_id);
CREATE INDEX IF NOT EXISTS idx_cultural_rel_type ON cultural_relationships (relationship_type);
CREATE INDEX IF NOT EXISTS idx_cultural_rel_origin ON cultural_relationships (proposal_origin);

ALTER TABLE cultural_relationship_evidence
    ADD COLUMN IF NOT EXISTS excerpt TEXT,
    ADD COLUMN IF NOT EXISTS added_by UUID REFERENCES users(id);

CREATE TABLE IF NOT EXISTS relationship_review_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    relationship_id UUID NOT NULL REFERENCES cultural_relationships(id) ON DELETE CASCADE,
    previous_status VARCHAR(30),
    new_status VARCHAR(30) NOT NULL,
    reviewer_id UUID REFERENCES users(id),
    review_notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_rel_review_history_rel ON relationship_review_history (relationship_id, created_at DESC);

CREATE TABLE IF NOT EXISTS discovery_profiles (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    preferred_languages JSONB NOT NULL DEFAULT '[]'::jsonb,
    preferred_regions JSONB NOT NULL DEFAULT '[]'::jsonb,
    cultural_categories JSONB NOT NULL DEFAULT '[]'::jsonb,
    historical_period_ids JSONB NOT NULL DEFAULT '[]'::jsonb,
    interests JSONB NOT NULL DEFAULT '[]'::jsonb,
    preferred_discovery_mode VARCHAR(30) NOT NULL DEFAULT 'HYBRID',
    personalization_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    tracking_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS discovery_profile_interests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    interest_type VARCHAR(40) NOT NULL CHECK (interest_type IN (
        'LANGUAGE', 'REGION', 'CATEGORY', 'HISTORICAL_PERIOD', 'RESEARCH_TOPIC'
    )),
    interest_value VARCHAR(150) NOT NULL,
    weight DOUBLE PRECISION NOT NULL DEFAULT 1.0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_discovery_interest UNIQUE (user_id, interest_type, interest_value)
);

CREATE INDEX IF NOT EXISTS idx_discovery_interests_user ON discovery_profile_interests (user_id);

CREATE TABLE IF NOT EXISTS recommendation_model_configs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    config_name VARCHAR(80) NOT NULL UNIQUE,
    semantic_weight DOUBLE PRECISION NOT NULL DEFAULT 0.35,
    relationship_weight DOUBLE PRECISION NOT NULL DEFAULT 0.25,
    language_weight DOUBLE PRECISION NOT NULL DEFAULT 0.15,
    period_weight DOUBLE PRECISION NOT NULL DEFAULT 0.10,
    category_weight DOUBLE PRECISION NOT NULL DEFAULT 0.08,
    geographic_weight DOUBLE PRECISION NOT NULL DEFAULT 0.07,
    max_same_collection INTEGER NOT NULL DEFAULT 3,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    updated_by UUID REFERENCES users(id),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO recommendation_model_configs (
    config_name, semantic_weight, relationship_weight, language_weight,
    period_weight, category_weight, geographic_weight, max_same_collection, enabled
) VALUES (
    'default-v1', 0.35, 0.25, 0.15, 0.10, 0.08, 0.07, 3, TRUE
) ON CONFLICT (config_name) DO NOTHING;

CREATE TABLE IF NOT EXISTS recommendation_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    context_record_id UUID REFERENCES archive_records(id) ON DELETE SET NULL,
    recommendation_category VARCHAR(40) NOT NULL,
    config_name VARCHAR(80) NOT NULL,
    candidate_count INTEGER NOT NULL DEFAULT 0,
    returned_count INTEGER NOT NULL DEFAULT 0,
    latency_ms BIGINT NOT NULL DEFAULT 0,
    personalized BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_rec_runs_user_time ON recommendation_runs (user_id, created_at DESC);

CREATE TABLE IF NOT EXISTS recommendation_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    run_id UUID NOT NULL REFERENCES recommendation_runs(id) ON DELETE CASCADE,
    archive_record_id UUID NOT NULL REFERENCES archive_records(id) ON DELETE CASCADE,
    rank_position INTEGER NOT NULL,
    score DOUBLE PRECISION NOT NULL,
    recommendation_category VARCHAR(40) NOT NULL,
    reasons JSONB NOT NULL DEFAULT '[]'::jsonb,
    evidence JSONB NOT NULL DEFAULT '[]'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_rec_items_run ON recommendation_items (run_id, rank_position);

CREATE TABLE IF NOT EXISTS recommendation_feedback (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    recommendation_item_id UUID REFERENCES recommendation_items(id) ON DELETE SET NULL,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    archive_record_id UUID REFERENCES archive_records(id) ON DELETE SET NULL,
    recommendation_category VARCHAR(40) NOT NULL,
    feedback_type VARCHAR(40) NOT NULL CHECK (feedback_type IN (
        'RELEVANT', 'PARTIALLY_RELEVANT', 'NOT_RELEVANT',
        'WRONG_LANGUAGE', 'DUPLICATE', 'INCORRECT_RELATIONSHIP', 'INSUFFICIENT_EVIDENCE'
    )),
    comment TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_rec_feedback_user ON recommendation_feedback (user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_rec_feedback_type ON recommendation_feedback (feedback_type);

CREATE TABLE IF NOT EXISTS research_pathways (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    organization_id UUID REFERENCES organizations(id) ON DELETE SET NULL,
    title VARCHAR(250) NOT NULL,
    description TEXT,
    root_record_id UUID REFERENCES archive_records(id) ON DELETE SET NULL,
    visibility VARCHAR(30) NOT NULL DEFAULT 'PRIVATE'
        CHECK (visibility IN ('PRIVATE', 'ORGANIZATION', 'PUBLIC')),
    filters JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_research_pathways_owner ON research_pathways (owner_user_id, updated_at DESC);
CREATE INDEX IF NOT EXISTS idx_research_pathways_visibility ON research_pathways (visibility);

CREATE TABLE IF NOT EXISTS research_pathway_nodes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pathway_id UUID NOT NULL REFERENCES research_pathways(id) ON DELETE CASCADE,
    archive_record_id UUID NOT NULL REFERENCES archive_records(id) ON DELETE CASCADE,
    entity_id UUID REFERENCES cultural_entities(id) ON DELETE SET NULL,
    step_order INTEGER NOT NULL,
    note TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_pathway_step UNIQUE (pathway_id, step_order)
);

CREATE TABLE IF NOT EXISTS research_pathway_edges (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pathway_id UUID NOT NULL REFERENCES research_pathways(id) ON DELETE CASCADE,
    source_node_id UUID NOT NULL REFERENCES research_pathway_nodes(id) ON DELETE CASCADE,
    target_node_id UUID NOT NULL REFERENCES research_pathway_nodes(id) ON DELETE CASCADE,
    relationship_id UUID REFERENCES cultural_relationships(id) ON DELETE SET NULL,
    relationship_type VARCHAR(40) NOT NULL,
    evidence_references JSONB NOT NULL DEFAULT '[]'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
