-- EchoArchive Phase 03 - Identity & Access Management
-- Database Migration V001: Create Identity Tables

-- Users table - local EchoArchive user profiles
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    display_name VARCHAR(150),
    email VARCHAR(255) UNIQUE NOT NULL,
    preferred_language VARCHAR(20) DEFAULT 'en',
    status VARCHAR(30) NOT NULL DEFAULT 'REGISTERED',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_login_at TIMESTAMPTZ
);

-- User identities table - mapping to external identity providers (Keycloak)
CREATE TABLE user_identities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    provider VARCHAR(50) NOT NULL,
    provider_subject VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE(provider, provider_subject)
);

-- Create indexes for common queries
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_status ON users(status);
CREATE INDEX idx_user_identities_user_id ON user_identities(user_id);
CREATE INDEX idx_user_identities_provider_subject ON user_identities(provider, provider_subject);

-- Comment on purpose
COMMENT ON TABLE users IS 'Local EchoArchive user profiles';
COMMENT ON TABLE user_identities IS 'External identity provider mappings';