-- Phase 08: Evidence Management Tables
-- Version: V17__create_evidence_tables.sql

-- Evidence table
CREATE TABLE evidence (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    archive_record_id UUID NOT NULL REFERENCES archive_records(id),
    evidence_type VARCHAR(50) NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    media_asset_id UUID REFERENCES media_assets(id),
    external_source_url VARCHAR(1024),
    publisher VARCHAR(255),
    author VARCHAR(255),
    publication_date DATE,
    reference_identifier VARCHAR(255),
    submitted_by UUID NOT NULL REFERENCES identities(id),
    submitted_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Evidence assessments table
CREATE TABLE evidence_assessments (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    evidence_id UUID NOT NULL REFERENCES evidence(id),
    assessed_by UUID NOT NULL REFERENCES identities(id),
    assessment_score DECIMAL(3,2),
    reliability_score DECIMAL(3,2),
    relevance_score DECIMAL(3,2),
    overall_assessment VARCHAR(50),
    findings TEXT,
    method_used VARCHAR(255),
    confidence_level VARCHAR(50),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Evidence tags table
CREATE TABLE evidence_tags (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    evidence_id UUID NOT NULL REFERENCES evidence(id),
    tag_name VARCHAR(100) NOT NULL,
    tag_value TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Evidence relationships table
CREATE TABLE evidence_relationships (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    source_evidence_id UUID NOT NULL REFERENCES evidence(id),
    target_evidence_id UUID NOT NULL REFERENCES evidence(id),
    relationship_type VARCHAR(50) NOT NULL,
    description TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Evidence claims table
CREATE TABLE evidence_claims (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    evidence_id UUID NOT NULL REFERENCES evidence(id),
    claim_type VARCHAR(50) NOT NULL,
    claim_content TEXT,
    claim_status VARCHAR(50) DEFAULT 'PENDING',
    resolved_by UUID REFERENCES identities(id),
    resolved_at TIMESTAMP WITH TIME ZONE,
    resolution_notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for better query performance
CREATE INDEX idx_evidence_organization ON evidence(organization_id);
CREATE INDEX idx_evidence_record ON evidence(archive_record_id);
CREATE INDEX idx_evidence_type ON evidence(evidence_type);
CREATE INDEX idx_evidence_submitted_by ON evidence(submitted_by);
CREATE INDEX idx_evidence_assessments_evidence ON evidence_assessments(evidence_id);
CREATE INDEX idx_evidence_assessments_assessed_by ON evidence_assessments(assessed_by);
CREATE INDEX idx_evidence_tags_evidence ON evidence_tags(evidence_id);
CREATE INDEX idx_evidence_tags_name ON evidence_tags(tag_name);
CREATE INDEX idx_evidence_relationships_source ON evidence_relationships(source_evidence_id);
CREATE INDEX idx_evidence_relationships_target ON evidence_relationships(target_evidence_id);
CREATE INDEX idx_evidence_claims_evidence ON evidence_claims(evidence_id);
CREATE INDEX idx_evidence_claims_status ON evidence_claims(claim_status);
