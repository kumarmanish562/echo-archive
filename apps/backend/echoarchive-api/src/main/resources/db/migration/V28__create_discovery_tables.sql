-- EchoArchive Cultural Timeline & Geospatial Discovery
-- Database Migration V28: PostGIS Extensions, Geographic Locations, Regions, Disclosure Policies,
-- Historical Events, Temporal Associations, Cultural Relationships & Saved Discovery Views

CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE IF NOT EXISTS geographic_locations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(250) NOT NULL,
    normalized_name VARCHAR(250) NOT NULL,
    alternate_names JSONB NOT NULL DEFAULT '[]'::jsonb,
    country_code VARCHAR(2),
    administrative_level_1 VARCHAR(150),
    administrative_level_2 VARCHAR(150),
    administrative_level_3 VARCHAR(150),
    locality VARCHAR(150),
    location_type VARCHAR(50) NOT NULL DEFAULT 'LOCALITY',
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    geometry geometry(Geometry, 4326),
    public_display_geometry geometry(Geometry, 4326),
    precision VARCHAR(40) NOT NULL DEFAULT 'UNKNOWN',
    source_reference JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_geo_lat_range CHECK (latitude IS NULL OR (latitude >= -90.0 AND latitude <= 90.0)),
    CONSTRAINT chk_geo_lon_range CHECK (longitude IS NULL OR (longitude >= -180.0 AND longitude <= 180.0))
);

CREATE INDEX IF NOT EXISTS idx_geographic_locations_geometry ON geographic_locations USING GIST (geometry);
CREATE INDEX IF NOT EXISTS idx_geographic_locations_public_geom ON geographic_locations USING GIST (public_display_geometry);
CREATE INDEX IF NOT EXISTS idx_geographic_locations_country ON geographic_locations (country_code);
CREATE INDEX IF NOT EXISTS idx_geographic_locations_admin1 ON geographic_locations (administrative_level_1);
CREATE INDEX IF NOT EXISTS idx_geographic_locations_admin2 ON geographic_locations (administrative_level_2);
CREATE INDEX IF NOT EXISTS idx_geographic_locations_norm_name ON geographic_locations (normalized_name);
CREATE INDEX IF NOT EXISTS idx_geographic_locations_alt_names ON geographic_locations USING GIN (alternate_names);

CREATE TABLE IF NOT EXISTS geographic_regions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(200) NOT NULL,
    normalized_name VARCHAR(200) NOT NULL,
    region_code VARCHAR(80) UNIQUE,
    region_type VARCHAR(40) NOT NULL,
    parent_region_id UUID REFERENCES geographic_regions(id) ON DELETE SET NULL,
    country_code VARCHAR(2),
    centroid_lat DOUBLE PRECISION,
    centroid_lon DOUBLE PRECISION,
    boundary_geometry geometry(Geometry, 4326),
    valid_from_year INTEGER,
    valid_to_year INTEGER,
    is_historical BOOLEAN NOT NULL DEFAULT FALSE,
    description TEXT,
    source_reference JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_geographic_regions_boundary ON geographic_regions USING GIST (boundary_geometry);
CREATE INDEX IF NOT EXISTS idx_geographic_regions_parent ON geographic_regions (parent_region_id);
CREATE INDEX IF NOT EXISTS idx_geographic_regions_country_type ON geographic_regions (country_code, region_type);
CREATE INDEX IF NOT EXISTS idx_geographic_regions_norm_name ON geographic_regions (normalized_name);

CREATE TABLE IF NOT EXISTS geographic_name_variants (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    location_id UUID REFERENCES geographic_locations(id) ON DELETE CASCADE,
    region_id UUID REFERENCES geographic_regions(id) ON DELETE CASCADE,
    name VARCHAR(250) NOT NULL,
    normalized_name VARCHAR(250) NOT NULL,
    language_code VARCHAR(20),
    script_code VARCHAR(20),
    name_type VARCHAR(40) NOT NULL DEFAULT 'ALTERNATE',
    valid_from_year INTEGER,
    valid_to_year INTEGER,
    source_reference JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_name_variant_target CHECK (location_id IS NOT NULL OR region_id IS NOT NULL)
);

CREATE INDEX IF NOT EXISTS idx_geo_name_variants_location ON geographic_name_variants (location_id);
CREATE INDEX IF NOT EXISTS idx_geo_name_variants_region ON geographic_name_variants (region_id);
CREATE INDEX IF NOT EXISTS idx_geo_name_variants_norm ON geographic_name_variants (normalized_name);

CREATE TABLE IF NOT EXISTS geographic_disclosure_policies (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    location_id UUID NOT NULL REFERENCES geographic_locations(id) ON DELETE CASCADE,
    collection_id UUID REFERENCES collections(id) ON DELETE CASCADE,
    organization_id UUID REFERENCES organizations(id) ON DELETE CASCADE,
    visibility VARCHAR(30) NOT NULL DEFAULT 'RESTRICTED',
    generalization_level VARCHAR(40) NOT NULL DEFAULT 'DISTRICT',
    minimum_display_scale INTEGER,
    reason_code VARCHAR(80),
    approved_by UUID REFERENCES users(id),
    approved_at TIMESTAMPTZ,
    expires_at TIMESTAMPTZ,
    policy_version INTEGER NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_geo_disclosure_visibility CHECK (
        visibility IN ('PUBLIC_EXACT', 'PUBLIC_APPROXIMATE', 'ORGANIZATION_ONLY', 'RESTRICTED', 'HIDDEN')
    )
);

CREATE INDEX IF NOT EXISTS idx_geo_disclosure_location ON geographic_disclosure_policies (location_id);
CREATE INDEX IF NOT EXISTS idx_geo_disclosure_collection ON geographic_disclosure_policies (collection_id);
CREATE INDEX IF NOT EXISTS idx_geo_disclosure_org ON geographic_disclosure_policies (organization_id);

CREATE TABLE IF NOT EXISTS archive_geographic_associations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    archive_record_id UUID NOT NULL REFERENCES archive_records(id) ON DELETE CASCADE,
    location_id UUID NOT NULL REFERENCES geographic_locations(id) ON DELETE CASCADE,
    region_id UUID REFERENCES geographic_regions(id) ON DELETE SET NULL,
    association_type VARCHAR(40) NOT NULL,
    precision VARCHAR(40) NOT NULL DEFAULT 'UNKNOWN',
    original_place_name VARCHAR(250),
    description TEXT,
    source_reference JSONB NOT NULL DEFAULT '{}'::jsonb,
    verification_status VARCHAR(30) NOT NULL DEFAULT 'UNREVIEWED',
    is_inferred BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID REFERENCES users(id),
    reviewed_by UUID REFERENCES users(id),
    reviewed_at TIMESTAMPTZ,
    version_number INTEGER NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_archive_geo_assoc UNIQUE (archive_record_id, location_id, association_type)
);

CREATE INDEX IF NOT EXISTS idx_archive_geo_record ON archive_geographic_associations (archive_record_id);
CREATE INDEX IF NOT EXISTS idx_archive_geo_location ON archive_geographic_associations (location_id);
CREATE INDEX IF NOT EXISTS idx_archive_geo_region ON archive_geographic_associations (region_id);
CREATE INDEX IF NOT EXISTS idx_archive_geo_status ON archive_geographic_associations (verification_status);

CREATE TABLE IF NOT EXISTS historical_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title VARCHAR(300) NOT NULL,
    description TEXT,
    date_type VARCHAR(40) NOT NULL,
    date_precision VARCHAR(30) NOT NULL DEFAULT 'UNKNOWN',
    start_date DATE,
    end_date DATE,
    start_year INTEGER,
    end_year INTEGER,
    approximate_year INTEGER,
    sort_year DOUBLE PRECISION,
    calendar_system VARCHAR(40) NOT NULL DEFAULT 'GREGORIAN',
    display_date VARCHAR(200) NOT NULL,
    historical_period_id UUID REFERENCES historical_periods(id) ON DELETE SET NULL,
    uncertainty_explanation TEXT,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_historical_events_date_type ON historical_events (date_type);
CREATE INDEX IF NOT EXISTS idx_historical_events_precision ON historical_events (date_precision);
CREATE INDEX IF NOT EXISTS idx_historical_events_years ON historical_events (start_year, end_year, approximate_year);
CREATE INDEX IF NOT EXISTS idx_historical_events_sort_year ON historical_events (sort_year);
CREATE INDEX IF NOT EXISTS idx_historical_events_period ON historical_events (historical_period_id);

CREATE TABLE IF NOT EXISTS archive_temporal_associations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    archive_record_id UUID NOT NULL REFERENCES archive_records(id) ON DELETE CASCADE,
    historical_event_id UUID NOT NULL REFERENCES historical_events(id) ON DELETE CASCADE,
    association_type VARCHAR(40) NOT NULL DEFAULT 'DATE_DOCUMENTED',
    source_reference JSONB NOT NULL DEFAULT '{}'::jsonb,
    verification_status VARCHAR(30) NOT NULL DEFAULT 'UNREVIEWED',
    is_inferred BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID REFERENCES users(id),
    reviewed_by UUID REFERENCES users(id),
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_archive_temporal_assoc UNIQUE (archive_record_id, historical_event_id, association_type)
);

CREATE INDEX IF NOT EXISTS idx_archive_temporal_record ON archive_temporal_associations (archive_record_id);
CREATE INDEX IF NOT EXISTS idx_archive_temporal_event ON archive_temporal_associations (historical_event_id);
CREATE INDEX IF NOT EXISTS idx_archive_temporal_status ON archive_temporal_associations (verification_status);

CREATE TABLE IF NOT EXISTS cultural_relationships (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_record_id UUID NOT NULL REFERENCES archive_records(id) ON DELETE CASCADE,
    target_record_id UUID NOT NULL REFERENCES archive_records(id) ON DELETE CASCADE,
    relationship_type VARCHAR(40) NOT NULL,
    description TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'UNDER_REVIEW',
    created_by UUID REFERENCES users(id),
    reviewed_by UUID REFERENCES users(id),
    reviewed_at TIMESTAMPTZ,
    review_notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_cultural_rel_distinct CHECK (source_record_id <> target_record_id)
);

CREATE INDEX IF NOT EXISTS idx_cultural_rel_source ON cultural_relationships (source_record_id);
CREATE INDEX IF NOT EXISTS idx_cultural_rel_target ON cultural_relationships (target_record_id);
CREATE INDEX IF NOT EXISTS idx_cultural_rel_status ON cultural_relationships (status);

CREATE TABLE IF NOT EXISTS cultural_relationship_evidence (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    relationship_id UUID NOT NULL REFERENCES cultural_relationships(id) ON DELETE CASCADE,
    source_record_id UUID REFERENCES archive_records(id) ON DELETE SET NULL,
    knowledge_document_id UUID,
    knowledge_chunk_id UUID,
    source_reference JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_cultural_rel_ev_rel ON cultural_relationship_evidence (relationship_id);

CREATE TABLE IF NOT EXISTS discovery_saved_views (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(180) NOT NULL,
    description TEXT,
    filter_state JSONB NOT NULL DEFAULT '{}'::jsonb,
    viewport JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_discovery_saved_views_user ON discovery_saved_views (user_id);

CREATE TABLE IF NOT EXISTS discovery_usage_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    event_type VARCHAR(60) NOT NULL,
    region_id UUID REFERENCES geographic_regions(id) ON DELETE SET NULL,
    historical_period_id UUID REFERENCES historical_periods(id) ON DELETE SET NULL,
    duration_ms BIGINT,
    result_count INTEGER,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_discovery_usage_event_type ON discovery_usage_events (event_type, created_at);
