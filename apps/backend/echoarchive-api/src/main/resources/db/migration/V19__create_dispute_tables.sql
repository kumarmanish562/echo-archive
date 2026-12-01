-- Phase 08: Dispute Management Tables
-- Version: V19__create_dispute_tables.sql

-- Verification disputes table
CREATE TABLE verification_disputes (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    verification_case_id UUID NOT NULL REFERENCES verification_cases(id),
    claim_id UUID NOT NULL,
    dispute_raiser_id UUID NOT NULL REFERENCES identities(id),
    status VARCHAR(50) NOT NULL DEFAULT 'OPEN',
    reason TEXT,
    assigned_to UUID REFERENCES identities(id),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Dispute responses table
CREATE TABLE dispute_responses (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    dispute_id UUID NOT NULL REFERENCES verification_disputes(id),
    user_id UUID NOT NULL REFERENCES identities(id),
    content TEXT NOT NULL,
    response_type VARCHAR(50) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Dispute escalation table
CREATE TABLE dispute_escalations (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    dispute_id UUID NOT NULL REFERENCES verification_disputes(id),
    escalated_by UUID NOT NULL REFERENCES identities(id),
    escalation_level VARCHAR(50) NOT NULL,
    assigned_to UUID REFERENCES identities(id),
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Dispute resolution table
CREATE TABLE dispute_resolutions (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    dispute_id UUID NOT NULL REFERENCES verification_disputes(id),
    resolved_by UUID NOT NULL REFERENCES identities(id),
    resolution_type VARCHAR(50) NOT NULL,
    resolution_details TEXT,
    resolved_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Dispute timeline table (audit trail)
CREATE TABLE dispute_timeline (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    dispute_id UUID NOT NULL REFERENCES verification_disputes(id),
    event_type VARCHAR(50) NOT NULL,
    event_details TEXT,
    affected_by UUID REFERENCES identities(id),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for better query performance
CREATE INDEX idx_verification_disputes_organization ON verification_disputes(organization_id);
CREATE INDEX idx_verification_disputes_case ON verification_disputes(verification_case_id);
CREATE INDEX idx_verification_disputes_claim ON verification_disputes(claim_id);
CREATE INDEX idx_verification_disputes_raiser ON verification_disputes(dispute_raiser_id);
CREATE INDEX idx_verification_disputes_status ON verification_disputes(status);
CREATE INDEX idx_dispute_responses_dispute ON dispute_responses(dispute_id);
CREATE INDEX idx_dispute_responses_user ON dispute_responses(user_id);
CREATE INDEX idx_dispute_escalations_dispute ON dispute_escalations(dispute_id);
CREATE INDEX idx_dispute_escalations_level ON dispute_escalations(escalation_level);
CREATE INDEX idx_dispute_resolutions_dispute ON dispute_resolutions(dispute_id);
CREATE INDEX idx_dispute_timeline_dispute ON dispute_timeline(dispute_id);
CREATE INDEX idx_dispute_timeline_event ON dispute_timeline(event_type);
