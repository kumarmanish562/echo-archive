# Database Design

## 1. Overview

EchoArchive uses PostgreSQL 16 as the primary database with PostGIS for geospatial data and pgvector for vector similarity search. This document details the complete database schema design.

## 2. Database Architecture

### 2.1 Database Layout

```
echoarchive
├── user_schema                    # User and authentication data
├── organization_schema            # Organization and team data
├── collection_schema              # Collection and record data
├── media_schema                   # Media files and processing
├── search_schema                  # Search index data
├── access_schema                  # Access control and permissions
├── audit_schema                   # Audit logs
└── notification_schema            # Notification data
```

### 2.2 Schema Strategy

| Schema | Purpose | Tables | Size Estimate |
|--------|---------|--------|---------------|
| user_schema | User accounts and authentication | 8 | ~500MB |
| organization_schema | Organizations and membership | 6 | ~200MB |
| collection_schema | Collections and records | 12 | ~2GB |
| media_schema | Media files and processing | 5 | ~10GB |
| search_schema | Search index and analytics | 4 | ~5GB |
| access_schema | Access control and permissions | 5 | ~1GB |
| audit_schema | Audit logging | 2 | ~2GB |
| notification_schema | Notifications | 4 | ~100MB |

## 3. Core Tables

### 3.1 User Schema

#### users Table

```sql
CREATE SCHEMA user_schema;

CREATE TABLE user_schema.users (
    user_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(255) NOT NULL UNIQUE,
    email_verified BOOLEAN DEFAULT FALSE,
    password_hash VARCHAR(255) NOT NULL,
    password_salt VARCHAR(255) NOT NULL,
    password_reset_token VARCHAR(255),
    password_reset_expires TIMESTAMPTZ,
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    display_name VARCHAR(255),
    avatar_url VARCHAR(500),
    bio TEXT,
    timezone VARCHAR(100) DEFAULT 'UTC',
    language VARCHAR(10) DEFAULT 'en',
    last_login TIMESTAMPTZ,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    deleted_at TIMESTAMPTZ,
    
    CONSTRAINT email_format CHECK (email ~* '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$')
);

CREATE INDEX idx_users_email ON user_schema.users(email);
CREATE INDEX idx_users_is_active ON user_schema.users(is_active);
CREATE INDEX idx_users_created_at ON user_schema.users(created_at);
```

#### user_auth_providers Table

```sql
CREATE TABLE user_schema.user_auth_providers (
    provider_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES user_schema.users(user_id) ON DELETE CASCADE,
    provider_name VARCHAR(50) NOT NULL, -- google, orcid, github, etc.
    provider_id VARCHAR(255) NOT NULL,
    access_token TEXT,
    refresh_token TEXT,
    expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    is_primary BOOLEAN DEFAULT FALSE,
    
    UNIQUE(user_id, provider_name),
    UNIQUE(provider_name, provider_id)
);

CREATE INDEX idx_user_auth_user_id ON user_schema.user_auth_providers(user_id);
```

#### user_sessions Table

```sql
CREATE TABLE user_schema.user_sessions (
    session_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES user_schema.users(user_id) ON DELETE CASCADE,
    refresh_token UUID NOT NULL UNIQUE,
    ip_address INET,
    user_agent TEXT,
    device_type VARCHAR(50),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    expires_at TIMESTAMPTZ,
    last_used_at TIMESTAMPTZ DEFAULT NOW(),
    logged_out_at TIMESTAMPTZ
);

CREATE INDEX idx_user_sessions_user_id ON user_schema.user_sessions(user_id);
CREATE INDEX idx_user_sessions_active ON user_schema.user_sessions(is_active);
CREATE INDEX idx_user_sessions_expires ON user_schema.user_sessions(expires_at);
```

#### user_preferences Table

```sql
CREATE TABLE user_schema.user_preferences (
    preference_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES user_schema.users(user_id) ON DELETE CASCADE,
    theme VARCHAR(20) DEFAULT 'light', -- light, dark, auto
    notification_email BOOLEAN DEFAULT TRUE,
    notification_push BOOLEAN DEFAULT TRUE,
    default_locale VARCHAR(10) DEFAULT 'en',
    default_currency VARCHAR(3) DEFAULT 'USD',
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    
    UNIQUE(user_id)
);
```

#### user_audit_log Table

```sql
CREATE TABLE user_schema.user_audit_log (
    audit_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES user_schema.users(user_id),
    action VARCHAR(100) NOT NULL,
    action_details JSONB,
    ip_address INET,
    user_agent TEXT,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_user_audit_user_id ON user_schema.user_audit_log(user_id);
CREATE INDEX idx_user_audit_created_at ON user_schema.user_audit_log(created_at);
CREATE INDEX idx_user_audit_action ON user_schema.user_audit_log(action);
```

### 3.2 Organization Schema

#### organizations Table

```sql
CREATE SCHEMA organization_schema;

CREATE TABLE organization_schema.organizations (
    organization_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    slug VARCHAR(255) NOT NULL UNIQUE,
    description TEXT,
    website_url VARCHAR(500),
    logo_url VARCHAR(500),
    address JSONB,
    contact_email VARCHAR(255),
    contact_phone VARCHAR(100),
    billing_email VARCHAR(255),
    plan VARCHAR(50) DEFAULT 'free', -- free, basic, professional, enterprise
    max_members INTEGER DEFAULT 5,
    max_collections INTEGER DEFAULT 10,
    max_storage_gb INTEGER DEFAULT 10,
    storage_used_gb NUMERIC(10,2) DEFAULT 0,
    is_verified BOOLEAN DEFAULT FALSE,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    deleted_at TIMESTAMPTZ,
    
    CONSTRAINT plan_check CHECK (plan IN ('free', 'basic', 'professional', 'enterprise'))
);

CREATE INDEX idx_orgs_name ON organization_schema.organizations(name);
CREATE INDEX idx_orgs_slug ON organization_schema.organizations(slug);
CREATE INDEX idx_orgs_is_active ON organization_schema.organizations(is_active);
```

#### organization_members Table

```sql
CREATE TABLE organization_schema.organization_members (
    member_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organization_schema.organizations(organization_id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES user_schema.users(user_id) ON DELETE CASCADE,
    role VARCHAR(50) NOT NULL DEFAULT 'viewer', -- owner, admin, curator, researcher, viewer
    joined_at TIMESTAMPTZ DEFAULT NOW(),
    last_active_at TIMESTAMPTZ,
    is_active BOOLEAN DEFAULT TRUE,
    invited_by UUID REFERENCES user_schema.users(user_id),
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    
    UNIQUE(organization_id, user_id)
);

CREATE INDEX idx_org_members_org_id ON organization_schema.organization_members(organization_id);
CREATE INDEX idx_org_members_user_id ON organization_schema.organization_members(user_id);
CREATE INDEX idx_org_members_role ON organization_schema.organization_members(role);
```

#### organization_settings Table

```sql
CREATE TABLE organization_schema.organization_settings (
    setting_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organization_schema.organizations(organization_id) ON DELETE CASCADE,
    default_collection_access VARCHAR(20) DEFAULT 'private', -- public, authenticated, organization, private
    default_record_access VARCHAR(20) DEFAULT 'private',
    default_license VARCHAR(50) DEFAULT 'cc-by-4.0',
    enable_auditing BOOLEAN DEFAULT TRUE,
    enable_notifications BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    
    UNIQUE(organization_id)
);
```

#### organization_api_keys Table

```sql
CREATE TABLE organization_schema.organization_api_keys (
    api_key_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organization_schema.organizations(organization_id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,
    key_prefix VARCHAR(10) NOT NULL,
    key_hash VARCHAR(255) NOT NULL,
    scopes TEXT[], -- ['read', 'write', 'admin']
    is_active BOOLEAN DEFAULT TRUE,
    created_by UUID REFERENCES user_schema.users(user_id),
    created_at TIMESTAMPTZ DEFAULT NOW(),
    last_used_at TIMESTAMPTZ,
    expires_at TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ
);

CREATE INDEX idx_org_api_keys_org_id ON organization_schema.organization_api_keys(organization_id);
CREATE INDEX idx_org_api_keys_key_prefix ON organization_schema.organization_api_keys(key_prefix);
```

### 3.3 Collection Schema

#### collections Table

```sql
CREATE SCHEMA collection_schema;

CREATE TABLE collection_schema.collections (
    collection_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organization_schema.organizations(organization_id),
    parent_collection_id UUID REFERENCES collection_schema.collections(collection_id),
    name VARCHAR(255) NOT NULL,
    slug VARCHAR(255) NOT NULL,
    description TEXT,
    icon_url VARCHAR(500),
    metadata JSONB, -- Dublin Core metadata
    access_level VARCHAR(20) DEFAULT 'private', -- public, authenticated, organization, private
    license VARCHAR(50) DEFAULT 'cc-by-4.0',
    is_public BOOLEAN DEFAULT FALSE,
    is_deleted BOOLEAN DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    created_by UUID NOT NULL REFERENCES user_schema.users(user_id),
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    
    UNIQUE(organization_id, slug)
);

CREATE INDEX idx_collections_org_id ON collection_schema.collections(organization_id);
CREATE INDEX idx_collections_parent_id ON collection_schema.collections(parent_collection_id);
CREATE INDEX idx_collections_name ON collection_schema.collections(name);
CREATE INDEX idx_collections_is_public ON collection_schema.collections(is_public);
CREATE INDEX idx_collections_access_level ON collection_schema.collections(access_level);
```

#### collection_permissions Table

```sql
CREATE TABLE collection_schema.collection_permissions (
    permission_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    collection_id UUID NOT NULL REFERENCES collection_schema.collections(collection_id) ON DELETE CASCADE,
    user_id UUID REFERENCES user_schema.users(user_id),
    organization_id UUID REFERENCES organization_schema.organizations(organization_id),
    role VARCHAR(50) NOT NULL, -- owner, manager, editor, viewer
    granted_by UUID REFERENCES user_schema.users(user_id),
    granted_at TIMESTAMPTZ DEFAULT NOW(),
    expires_at TIMESTAMPTZ,
    is_active BOOLEAN DEFAULT TRUE,
    
    CHECK ((user_id IS NULL) <> (organization_id IS NULL))
);

CREATE INDEX idx_collection_perms_collection_id ON collection_schema.collection_permissions(collection_id);
CREATE INDEX idx_collection_perms_user_id ON collection_schema.collection_permissions(user_id);
CREATE INDEX idx_collection_perms_org_id ON collection_schema.collection_permissions(organization_id);
```

#### collection_tags Table

```sql
CREATE TABLE collection_schema.collection_tags (
    tag_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    collection_id UUID NOT NULL REFERENCES collection_schema.collections(collection_id) ON DELETE CASCADE,
    tag_name VARCHAR(100) NOT NULL,
    tag_value TEXT,
    is_system_tag BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    
    UNIQUE(collection_id, tag_name, tag_value)
);

CREATE INDEX idx_collection_tags_collection_id ON collection_schema.collection_tags(collection_id);
CREATE INDEX idx_collection_tags_name ON collection_schema.collection_tags(tag_name);
```

#### collection_statistics Table

```sql
CREATE TABLE collection_schema.collection_statistics (
    stat_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    collection_id UUID NOT NULL REFERENCES collection_schema.collections(collection_id) ON DELETE CASCADE,
    total_records INTEGER DEFAULT 0,
    total_media_files INTEGER DEFAULT 0,
    total_storage_bytes BIGINT DEFAULT 0,
    last_updated TIMESTAMPTZ DEFAULT NOW(),
    unique_viewers INTEGER DEFAULT 0,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    
    UNIQUE(collection_id)
);
```

### 3.4 Record Schema

#### records Table

```sql
CREATE SCHEMA record_schema;

CREATE TABLE record_schema.records (
    record_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    collection_id UUID NOT NULL REFERENCES collection_schema.collections(collection_id),
    organization_id UUID NOT NULL REFERENCES organization_schema.organizations(organization_id),
    title VARCHAR(500) NOT NULL,
    description TEXT,
    status VARCHAR(50) DEFAULT 'draft', -- draft, in_review, approved, published, archived, preserved, restricted
    metadata JSONB NOT NULL DEFAULT '{}', -- Dublin Core metadata
    geographic_location GEOGRAPHY(POINT, 4326), -- PostGIS for coordinates
    temporal_coverage JSONB, -- {start: "2023-01-01", end: "2023-12-31"}
    is_public BOOLEAN DEFAULT FALSE,
    access_level VARCHAR(20) DEFAULT 'private',
    license VARCHAR(50) DEFAULT 'cc-by-4.0',
    created_by UUID NOT NULL REFERENCES user_schema.users(user_id),
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_by UUID REFERENCES user_schema.users(user_id),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    published_at TIMESTAMPTZ,
    archived_at TIMESTAMPTZ,
    preserved_at TIMESTAMPTZ,
    
    CHECK (status IN ('draft', 'in_review', 'approved', 'published', 'archived', 'preserved', 'restricted'))
);

CREATE INDEX idx_records_collection_id ON record_schema.records(collection_id);
CREATE INDEX idx_records_organization_id ON record_schema.records(organization_id);
CREATE INDEX idx_records_title ON record_schema.records(title);
CREATE INDEX idx_records_status ON record_schema.records(status);
CREATE INDEX idx_records_is_public ON record_schema.records(is_public);
CREATE INDEX idx_records_geographic ON record_schema.records USING GIST (geographic_location);
CREATE INDEX idx_records_created_at ON record_schema.records(created_at);
CREATE INDEX idx_records_temporal ON record_schema.records USING GIN (temporal_coverage);
```

#### record_media Table

```sql
CREATE TABLE record_schema.record_media (
    record_media_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    record_id UUID NOT NULL REFERENCES record_schema.records(record_id) ON DELETE CASCADE,
    media_id UUID NOT NULL REFERENCES media_schema.media_files(media_id),
    position INTEGER DEFAULT 0,
    is_primary BOOLEAN DEFAULT FALSE,
    metadata JSONB,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    
    UNIQUE(record_id, media_id)
);

CREATE INDEX idx_record_media_record_id ON record_schema.record_media(record_id);
CREATE INDEX idx_record_media_media_id ON record_schema.record_media(media_id);
CREATE INDEX idx_record_media_position ON record_schema.record_media(position);
```

#### record_relationships Table

```sql
CREATE TABLE record_schema.record_relationships (
    relationship_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    record_id UUID NOT NULL REFERENCES record_schema.records(record_id) ON DELETE CASCADE,
    related_record_id UUID NOT NULL REFERENCES record_schema.records(record_id) ON DELETE CASCADE,
    relationship_type VARCHAR(100) NOT NULL, -- related_to, part_of, similar_to, cited_in
    relationship_direction VARCHAR(20) DEFAULT 'bidirectional', -- bidirectional, source, target
    metadata JSONB,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    
    UNIQUE(record_id, related_record_id, relationship_type),
    CHECK (record_id != related_record_id)
);

CREATE INDEX idx_record_rels_record_id ON record_schema.record_relationships(record_id);
CREATE INDEX idx_record_rels_related_id ON record_schema.record_relationships(related_record_id);
CREATE INDEX idx_record_rels_type ON record_schema.record_relationships(relationship_type);
```

#### record_history Table

```sql
CREATE TABLE record_schema.record_history (
    history_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    record_id UUID NOT NULL REFERENCES record_schema.records(record_id) ON DELETE CASCADE,
    user_id UUID REFERENCES user_schema.users(user_id),
    action VARCHAR(100) NOT NULL, -- create, update, status_change, delete
    previous_state JSONB,
    current_state JSONB,
    ip_address INET,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_record_history_record_id ON record_schema.record_history(record_id);
CREATE INDEX idx_record_history_user_id ON record_schema.record_history(user_id);
CREATE INDEX idx_record_history_action ON record_schema.record_history(action);
CREATE INDEX idx_record_history_created_at ON record_schema.record_history(created_at);
```

#### record_access_requests Table

```sql
CREATE TABLE record_schema.record_access_requests (
    request_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    record_id UUID NOT NULL REFERENCES record_schema.records(record_id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES user_schema.users(user_id),
    requested_role VARCHAR(50), -- viewer, editor, owner
    justification TEXT,
    status VARCHAR(50) DEFAULT 'pending', -- pending, approved, denied, revoked
    responded_by UUID REFERENCES user_schema.users(user_id),
    responded_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    
    CHECK (status IN ('pending', 'approved', 'denied', 'revoked'))
);

CREATE INDEX idx_record_access_requests_record_id ON record_schema.record_access_requests(record_id);
CREATE INDEX idx_record_access_requests_user_id ON record_schema.record_access_requests(user_id);
CREATE INDEX idx_record_access_requests_status ON record_schema.record_access_requests(status);
```

### 3.5 Media Schema

#### media_files Table

```sql
CREATE SCHEMA media_schema;

CREATE TABLE media_schema.media_files (
    media_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organization_schema.organizations(organization_id),
    file_name VARCHAR(500) NOT NULL,
    file_path VARCHAR(1000) NOT NULL, -- S3 key or local path
    file_size_bytes BIGINT NOT NULL,
    file_type VARCHAR(100) NOT NULL, -- image/jpeg, audio/mpeg, video/mp4, application/pdf
    file_format VARCHAR(50), -- jpeg, mp3, mp4, pdf
    checksum VARCHAR(255), -- SHA-256 hash
    checksum_algorithm VARCHAR(50) DEFAULT 'sha-256',
    metadata JSONB, -- Technical metadata
    status VARCHAR(50) DEFAULT 'uploaded', -- uploaded, processing, available, deprecated, deleted
    processing_progress INTEGER DEFAULT 0,
    error_message TEXT,
    created_by UUID NOT NULL REFERENCES user_schema.users(user_id),
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    processed_at TIMESTAMPTZ,
    deleted_at TIMESTAMPTZ
);

CREATE INDEX idx_media_org_id ON media_schema.media_files(organization_id);
CREATE INDEX idx_media_file_type ON media_schema.media_files(file_type);
CREATE INDEX idx_media_status ON media_schema.media_files(status);
CREATE INDEX idx_media_created_at ON media_schema.media_files(created_at);
```

#### media_thumbnails Table

```sql
CREATE TABLE media_schema.media_thumbnails (
    thumbnail_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    media_id UUID NOT NULL REFERENCES media_schema.media_files(media_id) ON DELETE CASCADE,
    size_width INTEGER NOT NULL,
    size_height INTEGER NOT NULL,
    file_path VARCHAR(1000) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    
    UNIQUE(media_id, size_width, size_height)
);

CREATE INDEX idx_media_thumbs_media_id ON media_schema.media_thumbnails(media_id);
```

#### media_processing_jobs Table

```sql
CREATE TABLE media_schema.media_processing_jobs (
    job_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    media_id UUID NOT NULL REFERENCES media_schema.media_files(media_id) ON DELETE CASCADE,
    job_type VARCHAR(100) NOT NULL, -- thumbnail, metadata_extract, transcoding, ocr
    status VARCHAR(50) DEFAULT 'queued', -- queued, processing, completed, failed
    progress INTEGER DEFAULT 0,
    error_message TEXT,
    retry_count INTEGER DEFAULT 0,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    failed_at TIMESTAMPTZ
);

CREATE INDEX idx_media_jobs_media_id ON media_schema.media_processing_jobs(media_id);
CREATE INDEX idx_media_jobs_status ON media_schema.media_processing_jobs(status);
CREATE INDEX idx_media_jobs_created_at ON media_schema.media_processing_jobs(created_at);
```

### 3.6 Search Schema

#### search_index Table

```sql
CREATE SCHEMA search_schema;

CREATE TABLE search_schema.search_index (
    index_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    record_id UUID NOT NULL REFERENCES record_schema.records(record_id) ON DELETE CASCADE,
    organization_id UUID NOT NULL REFERENCES organization_schema.organizations(organization_id),
    collection_id UUID NOT NULL REFERENCES collection_schema.collections(collection_id),
    title_vector TSVECTOR,
    description_vector TSVECTOR,
    metadata_vector TSVECTOR,
    full_text_vector TSVECTOR,
    tags TEXT[],
    languages TEXT[],
    geographic_location GEOGRAPHY(POINT, 4326),
    temporal_start DATE,
    temporal_end DATE,
    record_status VARCHAR(50),
    record_access_level VARCHAR(20),
    last_indexed_at TIMESTAMPTZ DEFAULT NOW(),
    
    FULLTEXT(title_vector),
    FULLTEXT(description_vector),
    FULLTEXT(metadata_vector),
    FULLTEXT(full_text_vector)
);

CREATE INDEX idx_search_fulltext ON search_schema.search_index USING GIN (full_text_vector);
CREATE INDEX idx_search_geographic ON search_schema.search_index USING GIST (geographic_location);
CREATE INDEX idx_search_temporal ON search_schema.search_index(temporal_start, temporal_end);
CREATE INDEX idx_search_tags ON search_schema.search_index USING GIN (tags);
CREATE INDEX idx_search_languages ON search_schema.search_index USING GIN (languages);
```

#### search_analytics Table

```sql
CREATE TABLE search_schema.search_analytics (
    analytics_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    search_query TEXT NOT NULL,
    search_query_vector TSVECTOR,
    results_count INTEGER,
    results_returned INTEGER,
    user_id UUID REFERENCES user_schema.users(user_id),
    organization_id UUID REFERENCES organization_schema.organizations(organization_id),
    filters_applied JSONB,
    search_type VARCHAR(50), -- keyword, semantic, similarity
    click_through_rate NUMERIC(5,2),
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_search_analytics_query ON search_schema.search_analytics USING GIN (search_query_vector);
CREATE INDEX idx_search_analytics_created_at ON search_schema.search_analytics(created_at);
CREATE INDEX idx_search_analytics_user_id ON search_schema.search_analytics(user_id);
```

#### similarity_index Table

```sql
CREATE TABLE search_schema.similarity_index (
    similarity_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    media_id UUID NOT NULL REFERENCES media_schema.media_files(media_id),
    embedding_vector VECTOR(512), -- pgvector
    embedding_type VARCHAR(50), -- image, audio, document
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_similarity_embedding ON search_schema.similarity_index 
    USING ivfflat (embedding_vector vector_cosine_ops) WITH (lists = 100);
```

### 3.7 Access Schema

#### permissions Table

```sql
CREATE SCHEMA access_schema;

CREATE TABLE access_schema.permissions (
    permission_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES user_schema.users(user_id),
    resource_type VARCHAR(50) NOT NULL, -- organization, collection, record, media
    resource_id UUID NOT NULL,
    permission_type VARCHAR(50) NOT NULL, -- read, write, delete, admin, manage_permissions
    granted_by UUID REFERENCES user_schema.users(user_id),
    granted_at TIMESTAMPTZ DEFAULT NOW(),
    expires_at TIMESTAMPTZ,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    
    CHECK (resource_type IN ('organization', 'collection', 'record', 'media'))
);

CREATE INDEX idx_permissions_user_id ON access_schema.permissions(user_id);
CREATE INDEX idx_permissions_resource ON access_schema.permissions(resource_type, resource_id);
CREATE INDEX idx_permissions_permission_type ON access_schema.permissions(permission_type);
```

#### roles Table

```sql
CREATE TABLE access_schema.roles (
    role_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organization_schema.organizations(organization_id),
    name VARCHAR(100) NOT NULL,
    description TEXT,
    permissions TEXT[] NOT NULL,
    is_default BOOLEAN DEFAULT FALSE,
    is_system_role BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    
    UNIQUE(organization_id, name)
);

CREATE INDEX idx_roles_org_id ON access_schema.roles(organization_id);
```

#### role_assignments Table

```sql
CREATE TABLE access_schema.role_assignments (
    assignment_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    role_id UUID NOT NULL REFERENCES access_schema.roles(role_id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES user_schema.users(user_id) ON DELETE CASCADE,
    resource_type VARCHAR(50) NOT NULL,
    resource_id UUID NOT NULL,
    granted_by UUID REFERENCES user_schema.users(user_id),
    granted_at TIMESTAMPTZ DEFAULT NOW(),
    expires_at TIMESTAMPTZ,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    
    CHECK (resource_type IN ('organization', 'collection', 'record', 'media')),
    UNIQUE(role_id, user_id, resource_type, resource_id)
);

CREATE INDEX idx_role_assignments_role_id ON access_schema.role_assignments(role_id);
CREATE INDEX idx_role_assignments_user_id ON access_schema.role_assignments(user_id);
CREATE INDEX idx_role_assignments_resource ON access_schema.role_assignments(resource_type, resource_id);
```

#### access_audit_log Table

```sql
CREATE TABLE access_schema.access_audit_log (
    audit_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES user_schema.users(user_id),
    action VARCHAR(100) NOT NULL,
    resource_type VARCHAR(50) NOT NULL,
    resource_id UUID,
    permission_changed JSONB,
    ip_address INET,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_access_audit_user_id ON access_schema.access_audit_log(user_id);
CREATE INDEX idx_access_audit_resource ON access_schema.access_audit_log(resource_type, resource_id);
CREATE INDEX idx_access_audit_action ON access_schema.access_audit_log(action);
```

### 3.8 Audit Schema

#### audit_log Table

```sql
CREATE SCHEMA audit_schema;

CREATE TABLE audit_schema.audit_log (
    audit_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES user_schema.users(user_id),
    organization_id UUID REFERENCES organization_schema.organizations(organization_id),
    action VARCHAR(100) NOT NULL,
    action_category VARCHAR(50) NOT NULL, -- user, organization, collection, record, media, permission, system
    resource_type VARCHAR(50) NOT NULL,
    resource_id UUID,
    previous_state JSONB,
    current_state JSONB,
    ip_address INET,
    user_agent TEXT,
    severity VARCHAR(20) DEFAULT 'info', -- info, warning, error, critical
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_audit_user_id ON audit_schema.audit_log(user_id);
CREATE INDEX idx_audit_organization_id ON audit_schema.audit_log(organization_id);
CREATE INDEX idx_audit_action ON audit_schema.audit_log(action);
CREATE INDEX idx_audit_category ON audit_schema.audit_log(action_category);
CREATE INDEX idx_audit_resource ON audit_schema.audit_log(resource_type, resource_id);
CREATE INDEX idx_audit_severity ON audit_schema.audit_log(severity);
CREATE INDEX idx_audit_created_at ON audit_schema.audit_log(created_at);
```

### 3.9 Notification Schema

#### notifications Table

```sql
CREATE SCHEMA notification_schema;

CREATE TABLE notification_schema.notifications (
    notification_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES user_schema.users(user_id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL,
    body TEXT NOT NULL,
    notification_type VARCHAR(50) NOT NULL, -- system, security, update, reminder, custom
    related_resource_type VARCHAR(50), -- organization, collection, record, media
    related_resource_id UUID,
    is_read BOOLEAN DEFAULT FALSE,
    read_at TIMESTAMPTZ,
    action_url VARCHAR(500),
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_notifications_user_id ON notification_schema.notifications(user_id);
CREATE INDEX idx_notifications_is_read ON notification_schema.notifications(is_read);
CREATE INDEX idx_notifications_created_at ON notification_schema.notifications(created_at);
```

#### notification_subscriptions Table

```sql
CREATE TABLE notification_schema.notification_subscriptions (
    subscription_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES user_schema.users(user_id) ON DELETE CASCADE,
    notification_type VARCHAR(50) NOT NULL,
    channel VARCHAR(50) NOT NULL, -- email, push, in_app
    is_subscribed BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    
    UNIQUE(user_id, notification_type, channel)
);

CREATE INDEX idx_notification_subs_user_id ON notification_schema.notification_subscriptions(user_id);
```

## 4. PostGIS Geometry Strategy

### 4.1 Spatial Data Model

```sql
-- Enable PostGIS extension
CREATE EXTENSION IF NOT EXISTS postgis;

-- Geography-based coordinates (spherical, more accurate for global data)
-- Use GEOGRAPHY for global coverage and accurate distance calculations
-- Use GEOMETRY for local coverage and better performance

-- Example: Geographic location for records
geographic_location GEOGRAPHY(POINT, 4326)

-- Example: Spatial range for regions
region_boundary GEOGRAPHY(POLYGON, 4326)

-- Example: Linear features
collection_path GEOGRAPHY(LINESTRING, 4326)
```

### 4.2 Spatial Indexes

```sql
-- GiST index for spatial queries
CREATE INDEX idx_collections_geographic ON collection_schema.collections 
    USING GIST (geographic_location);

-- Example spatial queries

-- Find records within radius
SELECT * FROM record_schema.records 
WHERE ST_DWithin(geographic_location, ST_SetSRID(ST_MakePoint(-73.9857, 40.7484), 4326), 10000);

-- Find records within polygon
SELECT * FROM record_schema.records 
WHERE ST_Within(geographic_location, ST_GeomFromText('POLYGON((-74 40, -73 40, -73 41, -74 41, -74 40))', 4326));

-- Find nearest records
SELECT record_id, ST_Distance(geographic_location, ST_SetSRID(ST_MakePoint(-73.9857, 40.7484), 4326)) as distance
FROM record_schema.records 
WHERE geographic_location IS NOT NULL 
ORDER BY distance 
LIMIT 10;
```

### 4.3 Spatial Query Considerations

| Use Case | Strategy | Index |
|----------|----------|-------|
| Nearby search | ST_DWithin | GiST on geography |
| Region query | ST_Within | GiST on geography |
| Distance sorting | ST_Distance | GiST on geography |
| Spatial joins | ST_Intersects | GiST on geography |

## 5. pgvector Storage Strategy

### 5.1 Vector Embeddings

```sql
-- Enable pgvector extension
CREATE EXTENSION IF NOT EXISTS vector;

-- Vector column types
embedding VECTOR(512)    -- 512-dimensional embedding
embedding VECTOR(1024)   -- 1024-dimensional embedding
embedding VECTOR(1536)   -- 1536-dimensional embedding (OpenAI text-embedding-3-large)
```

### 5.2 Vector Indexes

```sql
-- Create IVFFlat index for approximate nearest neighbor search
CREATE INDEX idx_similarity_embedding ON search_schema.similarity_index 
    USING ivfflat (embedding_vector vector_cosine_ops) WITH (lists = 100);

-- Create HNSW index for higher precision (slower but more accurate)
CREATE INDEX idx_similarity_hnsw ON search_schema.similarity_index 
    USING hnsw (embedding_vector vector_cosine_ops) WITH (m = 16, ef_construction = 64);
```

### 5.3 Vector Search Examples

```sql
-- Find similar images by embedding
SELECT media_id, 1 - (embedding_vector <=> '[0.1,0.2,0.3,...]') as similarity
FROM search_schema.similarity_index 
WHERE embedding_type = 'image'
ORDER BY similarity DESC 
LIMIT 10;

-- Find similar documents by embedding
SELECT record_id, media_id, 1 - (embedding_vector <=> :query_embedding) as similarity
FROM search_schema.similarity_index 
WHERE embedding_type = 'document'
ORDER BY similarity DESC 
LIMIT 10;

-- Hybrid search (text + vector)
SELECT r.record_id, 
       ts_rank_cd(full_text_vector, plainto_tsquery(:query)) as text_score,
       1 - (s.embedding_vector <=> :query_embedding) as vector_score,
       (ts_rank_cd(full_text_vector, plainto_tsquery(:query)) * 0.3) + 
       (1 - (s.embedding_vector <=> :query_embedding) * 0.7) as combined_score
FROM record_schema.records r
JOIN search_schema.search_index i ON r.record_id = i.record_id
LEFT JOIN search_schema.similarity_index s ON r.record_id = s.record_id
WHERE r.status = 'published'
ORDER BY combined_score DESC
LIMIT 20;
```

### 5.4 Vector Generation Strategy

| Media Type | Embedding Model | Dimension | Generation |
|------------|----------------|-----------|------------|
| Images | CLIP ViT-B/32 | 512 | On upload |
| Audio | OpenAI Whisper | 1536 | On upload |
| Text | text-embedding-3-small | 512 | On index |
| Documents | text-embedding-3-large | 1536 | On upload |

## 6. Database Performance Optimization

### 6.1 Connection Pooling

```yaml
# application.yml
spring:
  datasource:
    hikari:
      maximum-pool-size: 50
      minimum-idle: 10
      connection-timeout: 30000
      idle-timeout: 600000
      max-lifetime: 1800000
      health-check-properties:
        connection-test-query: SELECT 1
```

### 6.2 Query Optimization

| Strategy | Implementation |
|----------|----------------|
| Index Usage | Covered indexes for common queries |
| Query Caching | Redis cache for query results |
| Connection Pooling | HikariCP with optimized settings |
| Prepared Statements | Parameterized queries |
| Batch Operations | Bulk insert/update operations |
| Read Replicas | Separate read/write connections |

### 6.3 Migration Strategy

```sql
-- Version control for database schema
-- Use Flyway or Liquibase for migrations

-- Example migration
CREATE TABLE IF NOT EXISTS record_schema.migrations (
    version VARCHAR(50) PRIMARY KEY,
    applied_at TIMESTAMPTZ DEFAULT NOW(),
    description TEXT
);
```

## 7. Database Backup Strategy

### 7.1 Backup Schedule

| Data Type | Frequency | Retention | Method |
|-----------|-----------|-----------|--------|
| Full Database | Daily | 30 days | pg_dump + S3 |
| WAL Logs | Continuous | 7 days | S3 continuous archiving |
| Configuration | On change | Indefinite | S3 versioning |

### 7.2 Backup Commands

```bash
# Full backup
pg_dump -h localhost -U echoarchive -d echoarchive -F c -b -v -f /backup/echoarchive.dump

# WAL archive
archive_command = 'aws s3 cp %p s3://echoarchive-backups/wals/%f'

# Point-in-time recovery
pg_restore -h localhost -U echoarchive -d echoarchive --verbose /backup/echoarchive.dump
```

## 8. Security Considerations

### 8.1 Data Encryption

| Level | Method | Implementation |
|-------|--------|----------------|
| At Rest | AES-256 | PostgreSQL TDE or AWS RDS encryption |
| In Transit | TLS 1.3 | SSL/TLS connections |
| Fields | AES-GCM | Application-level encryption |

### 8.2 Access Control

| Strategy | Implementation |
|----------|----------------|
| Row-Level Security | PostgreSQL RLS policies |
| Column-Level Security | View-based restrictions |
| Field-Level Encryption | Application-level encryption |

### 8.3 Audit Logging

```sql
-- Enable statement logging
log_statement = 'ddl'
log_duration = on
log_min_duration_statement = 1000

-- Application-level audit
-- All sensitive operations logged to audit_schema.audit_log
```

---

**Version**: 1.0  
**Last Updated**: December 28, 2026  
**Next Review**: January 5, 2027
