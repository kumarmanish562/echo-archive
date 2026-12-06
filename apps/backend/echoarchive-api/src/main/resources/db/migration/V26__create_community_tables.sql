-- EchoArchive Phase 11 - Community Collaboration & Knowledge Contribution
-- Database Migration V26: Profiles, Discussions, Comments, Annotations, Contributions, Reviews, Moderation, Notifications & Reputation

CREATE TABLE IF NOT EXISTS community_profiles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    display_name VARCHAR(150) NOT NULL,
    bio TEXT,
    avatar_url VARCHAR(500),
    languages JSONB NOT NULL DEFAULT '[]'::jsonb,
    areas_of_interest JSONB NOT NULL DEFAULT '[]'::jsonb,
    expertise_areas JSONB NOT NULL DEFAULT '[]'::jsonb,
    cultural_knowledge_areas JSONB NOT NULL DEFAULT '[]'::jsonb,
    public_affiliations JSONB NOT NULL DEFAULT '[]'::jsonb,
    profile_visibility VARCHAR(30) NOT NULL DEFAULT 'PUBLIC'
        CHECK (profile_visibility IN ('PUBLIC', 'COMMUNITY', 'ORGANIZATION', 'PRIVATE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_community_profiles_visibility ON community_profiles(profile_visibility);

CREATE TABLE IF NOT EXISTS community_discussions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID REFERENCES organizations(id) ON DELETE CASCADE,
    collection_id UUID REFERENCES collections(id) ON DELETE CASCADE,
    archive_record_id UUID REFERENCES archive_records(id) ON DELETE CASCADE,
    created_by UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(250) NOT NULL,
    description TEXT NOT NULL,
    category VARCHAR(50) NOT NULL DEFAULT 'GENERAL_QUESTION'
        CHECK (category IN (
            'GENERAL_QUESTION', 'HISTORICAL_CONTEXT', 'TRANSLATION_HELP',
            'SOURCE_REQUEST', 'METADATA_CORRECTION', 'CULTURAL_INTERPRETATION', 'RESEARCH_DISCUSSION'
        )),
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN'
        CHECK (status IN ('OPEN', 'ANSWERED', 'RESOLVED', 'CLOSED', 'HIDDEN', 'REMOVED')),
    visibility VARCHAR(30) NOT NULL DEFAULT 'ORGANIZATION'
        CHECK (visibility IN ('PUBLIC', 'ORGANIZATION', 'RESTRICTED')),
    version BIGINT NOT NULL DEFAULT 0,
    last_activity_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_community_discussions_org ON community_discussions(organization_id);
CREATE INDEX IF NOT EXISTS idx_community_discussions_record ON community_discussions(archive_record_id);
CREATE INDEX IF NOT EXISTS idx_community_discussions_collection ON community_discussions(collection_id);
CREATE INDEX IF NOT EXISTS idx_community_discussions_activity ON community_discussions(last_activity_at DESC);

CREATE TABLE IF NOT EXISTS community_comments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    discussion_id UUID NOT NULL REFERENCES community_discussions(id) ON DELETE CASCADE,
    parent_comment_id UUID REFERENCES community_comments(id) ON DELETE CASCADE,
    created_by UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    content TEXT NOT NULL,
    mentioned_user_ids JSONB NOT NULL DEFAULT '[]'::jsonb,
    helpful_count INTEGER NOT NULL DEFAULT 0 CHECK (helpful_count >= 0),
    depth INTEGER NOT NULL DEFAULT 0 CHECK (depth >= 0),
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE', 'EDITED', 'DELETED', 'HIDDEN', 'REMOVED')),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_community_comments_discussion ON community_comments(discussion_id, created_at ASC);
CREATE INDEX IF NOT EXISTS idx_community_comments_parent ON community_comments(parent_comment_id);

CREATE TABLE IF NOT EXISTS discussion_followers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    discussion_id UUID NOT NULL REFERENCES community_discussions(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_discussion_follower UNIQUE (discussion_id, user_id)
);

CREATE TABLE IF NOT EXISTS community_annotations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    archive_record_id UUID NOT NULL REFERENCES archive_records(id) ON DELETE CASCADE,
    source_version INTEGER NOT NULL DEFAULT 1,
    target_type VARCHAR(50) NOT NULL
        CHECK (target_type IN (
            'RECORD_DESCRIPTION', 'PDF_PAGE', 'OCR_SEGMENT', 'TRANSCRIPTION_SEGMENT',
            'TRANSLATION_SEGMENT', 'AUDIO_TIMESTAMP', 'VIDEO_TIMESTAMP', 'IMAGE_REGION'
        )),
    target_id UUID,
    target_reference JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_by UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    content TEXT NOT NULL,
    edit_history JSONB NOT NULL DEFAULT '[]'::jsonb,
    annotation_type VARCHAR(50) NOT NULL DEFAULT 'CULTURAL_CONTEXT'
        CHECK (annotation_type IN (
            'CLARIFICATION', 'CULTURAL_CONTEXT', 'TRANSLATION_NOTE',
            'HISTORICAL_REFERENCE', 'CORRECTION_SUGGESTION', 'SOURCE_REFERENCE', 'QUESTION'
        )),
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN'
        CHECK (status IN ('OPEN', 'RESOLVED', 'STALE', 'HIDDEN', 'REMOVED')),
    resolved_by UUID REFERENCES users(id) ON DELETE SET NULL,
    resolved_at TIMESTAMPTZ,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_community_annotations_record ON community_annotations(archive_record_id, status);
CREATE INDEX IF NOT EXISTS idx_community_annotations_org ON community_annotations(organization_id);

CREATE TABLE IF NOT EXISTS knowledge_contributions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    archive_record_id UUID NOT NULL REFERENCES archive_records(id) ON DELETE CASCADE,
    contributor_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    contribution_type VARCHAR(50) NOT NULL
        CHECK (contribution_type IN (
            'METADATA_CORRECTION', 'CULTURAL_CONTEXT', 'TRANSLATION_SUGGESTION',
            'TRANSCRIPTION_CORRECTION', 'SOURCE_ADDITION', 'HISTORICAL_NOTE', 'ALTERNATIVE_INTERPRETATION'
        )),
    title VARCHAR(250) NOT NULL,
    proposed_content JSONB NOT NULL DEFAULT '{}'::jsonb,
    supporting_references JSONB NOT NULL DEFAULT '[]'::jsonb,
    base_record_version INTEGER NOT NULL DEFAULT 1,
    applied_record_version INTEGER,
    status VARCHAR(40) NOT NULL DEFAULT 'DRAFT'
        CHECK (status IN (
            'DRAFT', 'SUBMITTED', 'UNDER_REVIEW', 'NEEDS_CLARIFICATION',
            'APPROVED', 'REJECTED', 'WITHDRAWN', 'SUPERSEDED', 'CONFLICTING'
        )),
    idempotency_key VARCHAR(255),
    version BIGINT NOT NULL DEFAULT 0,
    submitted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_knowledge_contributions_org_status ON knowledge_contributions(organization_id, status);
CREATE INDEX IF NOT EXISTS idx_knowledge_contributions_record ON knowledge_contributions(archive_record_id);
CREATE INDEX IF NOT EXISTS idx_knowledge_contributions_contributor ON knowledge_contributions(contributor_id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_knowledge_contributions_idem
    ON knowledge_contributions (contributor_id, idempotency_key)
    WHERE idempotency_key IS NOT NULL;

CREATE TABLE IF NOT EXISTS contribution_reviews (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    contribution_id UUID NOT NULL REFERENCES knowledge_contributions(id) ON DELETE CASCADE,
    reviewer_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    decision VARCHAR(40) NOT NULL
        CHECK (decision IN ('APPROVE', 'REJECT', 'REQUEST_CLARIFICATION', 'REFER_TO_EXPERT', 'MARK_AS_CONFLICTING')),
    review_comment TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_contribution_reviews_contrib ON contribution_reviews(contribution_id, created_at ASC);

CREATE TABLE IF NOT EXISTS community_contribution_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    contribution_id UUID NOT NULL REFERENCES knowledge_contributions(id) ON DELETE CASCADE,
    actor_user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    from_status VARCHAR(40),
    to_status VARCHAR(40) NOT NULL,
    summary TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_community_contrib_history_id ON community_contribution_history(contribution_id, created_at ASC);

CREATE TABLE IF NOT EXISTS community_reports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID REFERENCES organizations(id) ON DELETE SET NULL,
    reporter_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    target_type VARCHAR(40) NOT NULL CHECK (target_type IN ('DISCUSSION', 'COMMENT', 'ANNOTATION', 'CONTRIBUTION', 'PROFILE')),
    target_id UUID NOT NULL,
    report_reason VARCHAR(50) NOT NULL
        CHECK (report_reason IN (
            'SPAM', 'HARASSMENT', 'HATEFUL_CONTENT', 'MISINFORMATION_CONCERN',
            'PRIVACY_VIOLATION', 'COPYRIGHT_CONCERN', 'CULTURAL_SENSITIVITY', 'OTHER'
        )),
    description TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN'
        CHECK (status IN ('OPEN', 'UNDER_REVIEW', 'RESOLVED', 'DISMISSED', 'ESCALATED')),
    assigned_moderator_id UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_community_reports_status ON community_reports(status, created_at DESC);

CREATE TABLE IF NOT EXISTS community_moderation_actions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    report_id UUID NOT NULL REFERENCES community_reports(id) ON DELETE CASCADE,
    moderator_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    action VARCHAR(40) NOT NULL
        CHECK (action IN (
            'DISMISS_REPORT', 'HIDE_CONTENT', 'REMOVE_CONTENT',
            'WARN_USER', 'TEMPORARILY_RESTRICT_USER', 'ESCALATE_TO_ADMIN'
        )),
    rationale TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS community_notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    notification_type VARCHAR(50) NOT NULL,
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    resource_type VARCHAR(50) NOT NULL,
    resource_id UUID NOT NULL,
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_community_notifications_user ON community_notifications(user_id, created_at DESC);

CREATE TABLE IF NOT EXISTS community_notification_preferences (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    discussion_replies BOOLEAN NOT NULL DEFAULT TRUE,
    mentions BOOLEAN NOT NULL DEFAULT TRUE,
    contribution_updates BOOLEAN NOT NULL DEFAULT TRUE,
    review_notifications BOOLEAN NOT NULL DEFAULT TRUE,
    moderation_notifications BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS community_reputation_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    organization_id UUID REFERENCES organizations(id) ON DELETE SET NULL,
    event_type VARCHAR(50) NOT NULL
        CHECK (event_type IN (
            'CONTRIBUTION_APPROVED', 'HELPFUL_ANNOTATION', 'RESEARCH_REFERENCE_ADDED',
            'TRANSLATION_ACCEPTED', 'DISCUSSION_RESOLVED', 'REVIEW_COMPLETED'
        )),
    points INTEGER NOT NULL CHECK (points > 0),
    source_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_community_reputation_user ON community_reputation_events(user_id, created_at DESC);
