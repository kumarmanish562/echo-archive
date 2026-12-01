-- Phase 08: Provenance Management Tables
-- Version: V16__create_provenance_tables.sql

-- Provenance records table
CREATE TABLE provenance_records (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    archive_record_id UUID NOT NULL REFERENCES archive_records(id),
    media_asset_id UUID REFERENCES media_assets(id),
    source_type VARCHAR(50) NOT NULL,
    source_name VARCHAR(255),
    collection_date TIMESTAMP WITH TIME ZONE,
    collection_date_precision VARCHAR(20),
    original_creation_date TIMESTAMP WITH TIME ZONE,
    creation_date_precision VARCHAR(20),
    collection_location GEOMETRY(POINT, 4326),
    acquisition_method VARCHAR(255),
    attribution_statement TEXT,
    rights_reference VARCHAR(255),
    confidence DECIMAL(3,2),
    notes TEXT,
    created_by UUID NOT NULL REFERENCES identities(id),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Custody events table
CREATE TABLE custody_events (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    archive_record_id UUID NOT NULL REFERENCES archive_records(id),
    event_type VARCHAR(50) NOT NULL,
    event_timestamp TIMESTAMP WITH TIME ZONE NOT NULL,
    party_id UUID NOT NULL REFERENCES identities(id),
    party_type VARCHAR(50) NOT NULL,
    party_role VARCHAR(50) NOT NULL,
    location GEOMETRY(POINT, 4326),
    description TEXT,
    metadata JSONB,
    hash_chain VARCHAR(64),
    prev_hash VARCHAR(64),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Provenance parties table
CREATE TABLE provenance_parties (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    party_type VARCHAR(50) NOT NULL,
    party_name VARCHAR(255) NOT NULL,
    contact_info JSONB,
    credentials TEXT,
    verified BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Provenance relationships table
CREATE TABLE provenance_relationships (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    source_party_id UUID NOT NULL REFERENCES provenance_parties(id),
    target_party_id UUID NOT NULL REFERENCES provenance_parties(id),
    relationship_type VARCHAR(50) NOT NULL,
    started_at TIMESTAMP WITH TIME ZONE,
    ended_at TIMESTAMP WITH TIME ZONE,
    description TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Custody checkpoints table
CREATE TABLE custody_checkpoints (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    archive_record_id UUID NOT NULL REFERENCES archive_records(id),
    checkpoint_type VARCHAR(50) NOT NULL,
    checkpoint_timestamp TIMESTAMP WITH TIME ZONE NOT NULL,
    verified_by UUID NOT NULL REFERENCES identities(id),
    checksum VARCHAR(64) NOT NULL,
    previous_checksum VARCHAR(64),
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Provenance verification table
CREATE TABLE provenance_verification (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    provenance_record_id UUID NOT NULL REFERENCES provenance_records(id),
    verified_by UUID NOT NULL REFERENCES identities(id),
    verified_at TIMESTAMP WITH TIME ZONE NOT NULL,
    verification_method VARCHAR(50) NOT NULL,
    confidence_score DECIMAL(3,2),
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for better query performance
CREATE INDEX idx_provenance_records_organization ON provenance_records(organization_id);
CREATE INDEX idx_provenance_records_record ON provenance_records(archive_record_id);
CREATE INDEX idx_provenance_records_media ON provenance_records(media_asset_id);
CREATE INDEX idx_custody_events_organization ON custody_events(organization_id);
CREATE INDEX idx_custody_events_record ON custody_events(archive_record_id);
CREATE INDEX idx_custody_events_timestamp ON custody_events(event_timestamp DESC);
CREATE INDEX idx_provenance_parties_organization ON provenance_parties(organization_id);
CREATE INDEX idx_provenance_relationships_organization ON provenance_relationships(organization_id);
CREATE INDEX idx_custody_checkpoints_organization ON custody_checkpoints(organization_id);
CREATE INDEX idx_custody_checkpoints_record ON custody_checkpoints(archive_record_id);
CREATE INDEX idx_provenance_verification_record ON provenance_verification(provenance_record_id);
