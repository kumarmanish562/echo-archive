-- Phase 08: Verification Management Tables
-- Version: V18__create_verification_tables.sql

-- Verification cases table
CREATE TABLE verification_cases (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    archive_record_id UUID NOT NULL REFERENCES archive_records(id),
    claim_id UUID NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'SUBMITTED',
    assigned_to UUID REFERENCES identities(id),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Verification reviews table
CREATE TABLE verification_reviews (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    verification_case_id UUID NOT NULL REFERENCES verification_cases(id),
    reviewer_id UUID NOT NULL REFERENCES identities(id),
    assessment TEXT,
    findings TEXT,
    confidence_score DECIMAL(3,2),
    submitted_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Verification decisions table
CREATE TABLE verification_decisions (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    verification_case_id UUID NOT NULL REFERENCES verification_cases(id),
    decision VARCHAR(50) NOT NULL,
    rationale TEXT,
    recorded_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    recorded_by UUID NOT NULL REFERENCES identities(id)
);

-- Verification assignments table
CREATE TABLE verification_assignments (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    verification_case_id UUID NOT NULL REFERENCES verification_cases(id),
    reviewer_id UUID NOT NULL REFERENCES identities(id),
    assigned_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP WITH TIME ZONE
);

-- Reviewer expertise table
CREATE TABLE reviewer_expertise (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    reviewer_id UUID NOT NULL REFERENCES identities(id),
    domain VARCHAR(100) NOT NULL,
    certification VARCHAR(255),
    years_of_experience INTEGER DEFAULT 0,
    verified BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Verification case status history table
CREATE TABLE verification_status_history (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    verification_case_id UUID NOT NULL REFERENCES verification_cases(id),
    from_status VARCHAR(50),
    to_status VARCHAR(50) NOT NULL,
    changed_by UUID NOT NULL REFERENCES identities(id),
    change_reason TEXT,
    changed_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for better query performance
CREATE INDEX idx_verification_cases_organization ON verification_cases(organization_id);
CREATE INDEX idx_verification_cases_record ON verification_cases(archive_record_id);
CREATE INDEX idx_verification_cases_claim ON verification_cases(claim_id);
CREATE INDEX idx_verification_cases_status ON verification_cases(status);
CREATE INDEX idx_verification_cases_assigned_to ON verification_cases(assigned_to);
CREATE INDEX idx_verification_reviews_case ON verification_reviews(verification_case_id);
CREATE INDEX idx_verification_reviews_reviewer ON verification_reviews(reviewer_id);
CREATE INDEX idx_verification_decisions_case ON verification_decisions(verification_case_id);
CREATE INDEX idx_verification_assignments_case ON verification_assignments(verification_case_id);
CREATE INDEX idx_verification_assignments_reviewer ON verification_assignments(reviewer_id);
CREATE INDEX idx_reviewer_expertise_reviewer ON reviewer_expertise(reviewer_id);
CREATE INDEX idx_reviewer_expertise_domain ON reviewer_expertise(domain);
CREATE INDEX idx_verification_status_history_case ON verification_status_history(verification_case_id);
