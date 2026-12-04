-- EchoArchive Phase 09 compatibility migration
-- Ensures multilingual knowledge source tables (from Phase 07 models) exist in clean PostgreSQL databases

CREATE TABLE IF NOT EXISTS transcriptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    archive_record_id UUID NOT NULL REFERENCES archive_records(id) ON DELETE CASCADE,
    media_asset_id UUID REFERENCES media_assets(id) ON DELETE SET NULL,
    language_id UUID NOT NULL REFERENCES languages(id),
    dialect_id UUID,
    status VARCHAR(40) NOT NULL DEFAULT 'SOURCE_AVAILABLE',
    source_type VARCHAR(40) NOT NULL DEFAULT 'MACHINE_GENERATED',
    provider VARCHAR(100),
    provider_version VARCHAR(50),
    version INTEGER NOT NULL DEFAULT 1,
    parent_version_id UUID,
    full_text TEXT,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS transcription_segments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    transcription_id UUID NOT NULL REFERENCES transcriptions(id) ON DELETE CASCADE,
    sequence_number INTEGER NOT NULL,
    start_time_ms BIGINT NOT NULL,
    end_time_ms BIGINT NOT NULL,
    text TEXT NOT NULL,
    speaker_label VARCHAR(150),
    confidence DOUBLE PRECISION,
    terminology_entry_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS translations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_transcription_id UUID NOT NULL REFERENCES transcriptions(id) ON DELETE CASCADE,
    source_translation_id UUID,
    source_language_id UUID NOT NULL REFERENCES languages(id),
    target_language_id UUID NOT NULL REFERENCES languages(id),
    translated_text TEXT NOT NULL,
    translation_method VARCHAR(50) NOT NULL DEFAULT 'HUMAN_TRANSLATION',
    provider VARCHAR(100),
    provider_version VARCHAR(50),
    status VARCHAR(40) NOT NULL DEFAULT 'TRANSLATION_DRAFT',
    version INTEGER NOT NULL DEFAULT 1,
    created_by UUID REFERENCES users(id),
    reviewed_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    reviewed_at TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS terminology_entries (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    canonical_term VARCHAR(300) NOT NULL,
    language_id UUID NOT NULL REFERENCES languages(id),
    dialect_id UUID,
    transliteration VARCHAR(300),
    definition TEXT,
    cultural_context TEXT,
    usage_notes TEXT,
    status VARCHAR(40) NOT NULL DEFAULT 'DRAFT',
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_transcriptions_record ON transcriptions(archive_record_id);
CREATE INDEX IF NOT EXISTS idx_transcriptions_status ON transcriptions(status);
CREATE INDEX IF NOT EXISTS idx_transcription_segments_tx ON transcription_segments(transcription_id, sequence_number);
CREATE INDEX IF NOT EXISTS idx_translations_tx ON translations(source_transcription_id);
CREATE INDEX IF NOT EXISTS idx_translations_status ON translations(status);
CREATE INDEX IF NOT EXISTS idx_terminology_org ON terminology_entries(organization_id);
CREATE INDEX IF NOT EXISTS idx_terminology_status ON terminology_entries(status);
