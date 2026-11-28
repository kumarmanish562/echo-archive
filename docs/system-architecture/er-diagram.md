# Entity Relationship Diagram

## 1. Overview

This document provides a comprehensive Entity Relationship Diagram (ERD) for the EchoArchive database, organized by domain schema.

## 2. User Schema ERD

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│                              USER SCHEMA                                        │
└─────────────────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────────┐
│                                users                                            │
├─────────────────────────────────────────────────────────────────────────────────┤
│ • user_id (PK)                                                                  │
│ • email                                                                         │
│ • email_verified                                                                │
│ • password_hash                                                                 │
│ • password_salt                                                                 │
│ • password_reset_token                                                          │
│ • password_reset_expires                                                        │
│ • first_name                                                                    │
│ • last_name                                                                     │
│ • display_name                                                                  │
│ • avatar_url                                                                    │
│ • bio                                                                           │
│ • timezone                                                                      │
│ • language                                                                      │
│ • last_login                                                                    │
│ • is_active                                                                     │
│ • created_at                                                                    │
│ • updated_at                                                                    │
│ • deleted_at                                                                    │
└─────────────────────────────────────────────────────────────────────────────────┘
                                     │
        ┌────────────────────────────┼────────────────────────────┐
        │                            │                            │
        ▼                            ▼                            ▼
┌──────────────────────────┐ ┌──────────────────────────┐ ┌──────────────────────────┐
│ user_auth_providers      │ │ user_sessions            │ │ user_preferences         │
├──────────────────────────┤ ├──────────────────────────┤ ├──────────────────────────┤
│ • provider_id (PK)       │ │ • session_id (PK)        │ │ • preference_id (PK)     │
│ • user_id (FK)           │ │ • user_id (FK)           │ │ • user_id (FK)           │
│ • provider_name          │ │ • refresh_token (UK)     │ │ • theme                  │
│ • provider_id            │ │ • ip_address             │ │ • notification_email     │
│ • access_token           │ │ • user_agent             │ │ • notification_push      │
│ • refresh_token          │ │ • device_type            │ │ • default_locale         │
│ • expires_at             │ │ • is_active              │ │ • default_currency       │
│ • created_at             │ │ • created_at             │ │ • created_at             │
│ • updated_at             │ │ • expires_at             │ │ • updated_at             │
│ • is_primary             │ │ • last_used_at           │ └──────────────────────────┘
│ • created_at             │ │ • logged_out_at          │
│ • updated_at             │ └──────────────────────────┘
└──────────────────────────┘                                         │
                                                                     ▼
┌─────────────────────────────────────────────────────────────────────────────────┐
│                           user_audit_log                                         │
├─────────────────────────────────────────────────────────────────────────────────┤
│ • audit_id (PK)                                                                 │
│ • user_id (FK)                                                                  │
│ • action                                                                        │
│ • action_details (JSONB)                                                        │
│ • ip_address                                                                    │
│ • user_agent                                                                    │
│ • created_at                                                                    │
└─────────────────────────────────────────────────────────────────────────────────┘
```

## 3. Organization Schema ERD

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│                           ORGANIZATION SCHEMA                                   │
└─────────────────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────────┐
│                             organizations                                        │
├─────────────────────────────────────────────────────────────────────────────────┤
│ • organization_id (PK)                                                          │
│ • name                                                                          │
│ • slug (UK)                                                                     │
│ • description                                                                   │
│ • website_url                                                                   │
│ • logo_url                                                                      │
│ • address (JSONB)                                                               │
│ • contact_email                                                                 │
│ • contact_phone                                                                 │
│ • billing_email                                                                 │
│ • plan                                                                          │
│ • max_members                                                                   │
│ • max_collections                                                               │
│ • max_storage_gb                                                                │
│ • storage_used_gb                                                               │
│ • is_verified                                                                   │
│ • is_active                                                                     │
│ • created_at                                                                    │
│ • updated_at                                                                    │
│ • deleted_at                                                                    │
└─────────────────────────────────────────────────────────────────────────────────┘
                                     │
        ┌────────────────────────────┼────────────────────────────┐
        │                            │                            │
        ▼                            ▼                            ▼
┌─────────────────────────────┐ ┌───────────────────────────┐ ┌─────────────────────────────┐
│ organization_members        │ │ organization_settings     │ │ organization_api_keys       │
├─────────────────────────────┤ ├───────────────────────────┤ ├─────────────────────────────┤
│ • member_id (PK)            │ │ • setting_id (PK)         │ │ • api_key_id (PK)           │
│ • organization_id (FK)      │ │ • organization_id (FK)    │ │ • organization_id (FK)      │
│ • user_id (FK)              │ │ • default_collection_access│ │ • name                      │
│ • role                      │ │ • default_record_access   │ │ • key_prefix              │
│ • joined_at                 │ │ • default_license         │ │ • key_hash                │
│ • last_active_at            │ │ • enable_auditing         │ │ • scopes (TEXT[])         │
│ • is_active                 │ │ • enable_notifications    │ │ • is_active               │
│ • invited_by (FK)           │ │ • created_at              │ │ • created_by (FK)         │
│ • created_at                │ │ • updated_at              │ │ • created_at              │
│ • updated_at                │ └───────────────────────────┘ │ • last_used_at            │
└─────────────────────────────┘                                 │ • expires_at              │
                                                                │ • revoked_at              │
┌───────────────────────────────────────────────────────────────└─────────────────────────────┘
```

## 4. Collection Schema ERD

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│                            COLLECTION SCHEMA                                    │
└─────────────────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────────┐
│                              collections                                        │
├─────────────────────────────────────────────────────────────────────────────────┤
│ • collection_id (PK)                                                            │
│ • organization_id (FK)                                                          │
│ • parent_collection_id (FK)                                                     │
│ • name                                                                          │
│ • slug                                                                          │
│ • description                                                                   │
│ • icon_url                                                                      │
│ • metadata (JSONB)                                                              │
│ • access_level                                                                  │
│ • license                                                                       │
│ • is_public                                                                     │
│ • is_deleted                                                                    │
│ • deleted_at                                                                    │
│ • created_by (FK)                                                               │
│ • created_at                                                                    │
│ • updated_at                                                                    │
└─────────────────────────────────────────────────────────────────────────────────┘
                                     │
        ┌────────────────────────────┼────────────────────────────┐
        │                            │                            │
        ▼                            ▼                            ▼
┌───────────────────────────────┐ ┌───────────────────────────┐ ┌───────────────────────────┐
│ collection_permissions        │ │ collection_tags           │ │ collection_statistics     │
├───────────────────────────────┤ ├───────────────────────────┤ ├───────────────────────────┤
│ • permission_id (PK)          │ │ • tag_id (PK)             │ │ • stat_id (PK)            │
│ • collection_id (FK)          │ │ • collection_id (FK)      │ │ • collection_id (FK)      │
│ • user_id (FK)                │ │ • tag_name                │ │ • total_records           │
│ • organization_id (FK)        │ │ • tag_value               │ │ • total_media_files       │
│ • role                        │ │ • is_system_tag           │ │ • total_storage_bytes     │
│ • granted_by (FK)             │ │ • created_at              │ │ • last_updated            │
│ • granted_at                  │ └───────────────────────────┘ │ • unique_viewers          │
│ • expires_at                  │                                 │ • created_at              │
│ • is_active                   │                                 │ • updated_at              │
└───────────────────────────────┘                                 └───────────────────────────┘
```

## 5. Record Schema ERD

```
┌─────────────────────────────────────────────────────────────────────────────────┐
|                              RECORD SCHEMA                                      │
└─────────────────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────────┐
|                                records                                          │
├─────────────────────────────────────────────────────────────────────────────────┤
| • record_id (PK)                                                                |
| • collection_id (FK)                                                            |
| • organization_id (FK)                                                          |
| • title                                                                         |
| • description                                                                   |
| • status                                                                        |
| • metadata (JSONB)                                                              |
| • geographic_location (GEOGRAPHY)                                               |
| • temporal_coverage (JSONB)                                                     |
| • is_public                                                                     |
| • access_level                                                                  |
| • license                                                                       |
| • created_by (FK)                                                               |
| • created_at                                                                    |
| • updated_by (FK)                                                               |
| • updated_at                                                                    |
| • published_at                                                                  |
| • archived_at                                                                   |
| • preserved_at                                                                  |
└─────────────────────────────────────────────────────────────────────────────────┘
                                     │
        ┌────────────────────────────┼────────────────────────────┐
        │                            │                            │
        ▼                            ▼                            ▼
┌─────────────────────────────┐ ┌───────────────────────────┐ ┌─────────────────────────────┐
│ record_media                │ │ record_relationships      │ │ record_history              │
├─────────────────────────────┤ ├───────────────────────────┤ ├─────────────────────────────┤
│ • record_media_id (PK)      │ │ • relationship_id (PK)    │ │ • history_id (PK)           │
│ • record_id (FK)            │ │ • record_id (FK)          │ │ • record_id (FK)            │
│ • media_id (FK)             │ │ • related_record_id (FK)  │ │ • user_id (FK)              │
│ • position                  │ │ • relationship_type       │ │ • action                    │
│ • is_primary                │ │ • relationship_direction  │ │ • previous_state (JSONB)    │
│ • metadata (JSONB)          │ │ • metadata (JSONB)        │ │ • current_state (JSONB)     │
│ • created_at                │ │ • created_at              │ │ • ip_address                │
└─────────────────────────────┘ │ • created_at              │ │ • created_at                │
                                └───────────────────────────┘ └─────────────────────────────┘
                                                                  
┌─────────────────────────────────────────────────────────────────────────────────┐
|                         record_access_requests                                  │
├─────────────────────────────────────────────────────────────────────────────────┤
| • request_id (PK)                                                               |
| • record_id (FK)                                                                |
| • user_id (FK)                                                                  |
| • requested_role                                                                |
| • justification                                                                 |
| • status                                                                        |
| • responded_by (FK)                                                             |
| • responded_at                                                                  |
| • created_at                                                                    |
| • updated_at                                                                    |
└─────────────────────────────────────────────────────────────────────────────────┘
```

## 6. Media Schema ERD

```
┌─────────────────────────────────────────────────────────────────────────────────┐
|                               MEDIA SCHEMA                                      │
└─────────────────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────────┐
|                             media_files                                         │
├─────────────────────────────────────────────────────────────────────────────────┤
| • media_id (PK)                                                                 |
| • organization_id (FK)                                                          |
| • file_name                                                                     |
| • file_path                                                                     |
| • file_size_bytes                                                               |
| • file_type                                                                     |
| • file_format                                                                   |
| • checksum                                                                      |
| • checksum_algorithm                                                            |
| • metadata (JSONB)                                                              |
| • status                                                                        |
| • processing_progress                                                           |
| • error_message                                                                 |
| • created_by (FK)                                                               |
| • created_at                                                                    |
| • updated_at                                                                    |
| • processed_at                                                                  |
| • deleted_at                                                                    |
└─────────────────────────────────────────────────────────────────────────────────┘
                                     │
        ┌────────────────────────────┼────────────────────────────┐
        │                            │                            │
        ▼                            ▼                            ▼
┌─────────────────────────────┐ ┌───────────────────────────┐ ┌─────────────────────────────┐
│ media_thumbnails            │ │ media_processing_jobs     │ │ record_media (in Record)    │
├─────────────────────────────┤ ├───────────────────────────┤ ├─────────────────────────────┤
│ • thumbnail_id (PK)         │ │ • job_id (PK)             │ │ • record_media_id (PK)      │
│ • media_id (FK)             │ │ • media_id (FK)           │ │ • record_id (FK)            │
│ • size_width                │ │ • job_type                │ │ • media_id (FK)             │
│ • size_height               │ │ • status                  │ │ • position                  │
│ • file_path                 │ │ • progress                │ │ • is_primary                │
│ • file_size_bytes           │ │ • error_message           │ │ • metadata (JSONB)          │
│ • created_at                │ │ • retry_count             │ │ • created_at                │
└─────────────────────────────┘ │ • created_at              │ └─────────────────────────────┘
                                │ • started_at              │
                                │ • completed_at            │
                                │ • failed_at               │
                                └───────────────────────────┘
```

## 7. Search Schema ERD

```
┌─────────────────────────────────────────────────────────────────────────────────┐
|                              SEARCH SCHEMA                                      │
└─────────────────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────────┐
|                             search_index                                        │
├─────────────────────────────────────────────────────────────────────────────────┤
| • index_id (PK)                                                                 |
| • record_id (FK)                                                                |
| • organization_id (FK)                                                          |
| • collection_id (FK)                                                            |
| • title_vector (TSVECTOR)                                                       |
| • description_vector (TSVECTOR)                                                 |
| • metadata_vector (TSVECTOR)                                                    |
| • full_text_vector (TSVECTOR)                                                   |
| • tags (TEXT[])                                                                 |
| • languages (TEXT[])                                                            |
| • geographic_location (GEOGRAPHY)                                               |
| • temporal_start (DATE)                                                         |
| • temporal_end (DATE)                                                           |
| • record_status                                                                 |
| • record_access_level                                                           |
| • last_indexed_at                                                               |
└─────────────────────────────────────────────────────────────────────────────────┘
                                     │
        ┌────────────────────────────┼────────────────────────────┐
        │                            │                            │
        ▼                            ▼                            ▼
┌─────────────────────────────┐ ┌───────────────────────────┐ ┌─────────────────────────────┐
│ search_analytics            │ │ similarity_index          │ │ record_media (in Record)    │
├─────────────────────────────┤ ├───────────────────────────┤ ├─────────────────────────────┤
│ • analytics_id (PK)         │ │ • similarity_id (PK)      │ │ • record_media_id (PK)      │
│ • search_query              │ │ • media_id (FK)           │ │ • record_id (FK)            │
│ • search_query_vector       │ │ • embedding_vector (VECTOR)│ │ • media_id (FK)             │
│ • results_count             │ │ • embedding_type          │ │ • position                  │
│ • results_returned          │ │ • created_at              │ │ • is_primary                │
│ • user_id (FK)              │ └───────────────────────────┘ │ • metadata (JSONB)          │
│ • organization_id (FK)      │                                 │ • created_at                │
│ • filters_applied (JSONB)   │                                 └─────────────────────────────┘
│ • search_type               │
│ • click_through_rate        │
│ • created_at                │
└─────────────────────────────┘
```

## 8. Access Schema ERD

```
┌─────────────────────────────────────────────────────────────────────────────────┐
|                              ACCESS SCHEMA                                      │
└─────────────────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────────┐
|                             permissions                                         │
├─────────────────────────────────────────────────────────────────────────────────┤
| • permission_id (PK)                                                            |
| • user_id (FK)                                                                  |
| • resource_type                                                                 |
| • resource_id                                                                   |
| • permission_type                                                               |
| • granted_by (FK)                                                               |
| • granted_at                                                                    |
| • expires_at                                                                    |
| • is_active                                                                     |
| • created_at                                                                    |
└─────────────────────────────────────────────────────────────────────────────────┘
                                     │
        ┌────────────────────────────┼────────────────────────────┐
        │                            │                            │
        ▼                            ▼                            ▼
┌─────────────────────────────┐ ┌───────────────────────────┐ ┌─────────────────────────────┐
│ roles                       │ │ role_assignments          │ │ access_audit_log            │
├─────────────────────────────┤ ├───────────────────────────┤ ├─────────────────────────────┤
│ • role_id (PK)              │ │ • assignment_id (PK)      │ │ • audit_id (PK)             │
│ • organization_id (FK)      │ │ • role_id (FK)            │ │ • user_id (FK)              │
│ • name                      │ │ • user_id (FK)            │ │ • action                    │
│ • description               │ │ • resource_type           │ │ • action_category           │
│ • permissions (TEXT[])      │ │ • resource_id             │ │ • resource_type             │
│ • is_default                │ │ • granted_by (FK)         │ │ • resource_id               │
│ • is_system_role            │ │ • granted_at              │ │ • permission_changed (JSONB)│
│ • created_at                │ │ • expires_at              │ │ • ip_address                │
│ • updated_at                │ │ • is_active               │ │ • created_at                │
└─────────────────────────────┘ │ • created_at              │ └─────────────────────────────┘
                                │ • updated_at              │
                                └───────────────────────────┘
```

## 9. Audit Schema ERD

```
┌─────────────────────────────────────────────────────────────────────────────────┐
|                              AUDIT SCHEMA                                       │
└─────────────────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────────┐
|                             audit_log                                           │
├─────────────────────────────────────────────────────────────────────────────────┤
| • audit_id (PK)                                                                 |
| • user_id (FK)                                                                  |
| • organization_id (FK)                                                          |
| • action                                                                        |
| • action_category                                                               |
| • resource_type                                                                 |
| • resource_id                                                                   |
| • previous_state (JSONB)                                                        |
| • current_state (JSONB)                                                         |
| • ip_address                                                                    |
| • user_agent                                                                    |
| • severity                                                                      |
| • created_at                                                                    |
└─────────────────────────────────────────────────────────────────────────────────┘
```

## 10. Notification Schema ERD

```
┌─────────────────────────────────────────────────────────────────────────────────┐
|                           NOTIFICATION SCHEMA                                   │
└─────────────────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────────┐
|                           notifications                                         │
├─────────────────────────────────────────────────────────────────────────────────┤
| • notification_id (PK)                                                          |
| • user_id (FK)                                                                  |
| • title                                                                         |
| • body                                                                          |
| • notification_type                                                             |
| • related_resource_type                                                         |
| • related_resource_id                                                           |
| • is_read                                                                       |
| • read_at                                                                       |
| • action_url                                                                    |
| • created_at                                                                    |
└─────────────────────────────────────────────────────────────────────────────────┘
                                     │
        ┌────────────────────────────┼────────────────────────────┐
        │                            │                            │
        ▼                            ▼                            ▼
┌─────────────────────────────┐ ┌───────────────────────────┐ ┌─────────────────────────────┐
│ notification_subscriptions  │ │ user_sessions (FK)        │ │ user_audit_log (FK)         │
├─────────────────────────────┤ ├───────────────────────────┤ ├─────────────────────────────┤
│ • subscription_id (PK)      │ │ session_id (FK)           │ │ audit_id (FK)               │
│ • user_id (FK)              │ │ refresh_token (UK)        │ │ action                      │
│ • notification_type         │ │ ip_address                │ │ action_details (JSONB)      │
│ • channel                   │ │ user_agent                │ │ ip_address                  │
│ • is_subscribed             │ │ device_type               │ │ user_agent                  │
│ • created_at                │ │ is_active                 │ │ created_at                  │
│ • updated_at                │ │ created_at                │ └─────────────────────────────┘
└─────────────────────────────┘ │ • expires_at              │
                                │ • last_used_at            │
                                │ • logged_out_at           │
                                └───────────────────────────┘
```

## 11. Key Relationships

### 11.1 Primary Relationships

| Source | Target | Cardinality | Description |
|--------|--------|-------------|-------------|
| users | user_auth_providers | 1:N | User authentication providers |
| users | user_sessions | 1:N | User active sessions |
| users | user_preferences | 1:1 | User preferences |
| users | user_audit_log | 1:N | User audit trail |
| users | permissions | 1:N | User granted permissions |
| users | role_assignments | 1:N | User role assignments |
| users | notifications | 1:N | User notifications |

### 11.2 Organization Relationships

| Source | Target | Cardinality | Description |
|--------|--------|-------------|-------------|
| organizations | organization_members | 1:N | Organization members |
| organizations | organization_settings | 1:1 | Organization settings |
| organizations | organization_api_keys | 1:N | Organization API keys |
| organizations | collections | 1:N | Organization collections |
| organizations | records | 1:N | Organization records |
| organizations | media_files | 1:N | Organization media |

### 11.3 Collection Relationships

| Source | Target | Cardinality | Description |
|--------|--------|-------------|-------------|
| collections | collection_permissions | 1:N | Collection permissions |
| collections | collection_tags | 1:N | Collection tags |
| collections | collection_statistics | 1:1 | Collection statistics |
| collections | records | 1:N | Collection records |

### 11.4 Record Relationships

| Source | Target | Cardinality | Description |
|--------|--------|-------------|-------------|
| records | record_media | 1:N | Record media attachments |
| records | record_relationships | 1:N | Record relationships |
| records | record_history | 1:N | Record version history |
| records | record_access_requests | 1:N | Record access requests |
| records | search_index | 1:1 | Record search index |
| records | search_analytics | 1:N | Record search analytics |

### 11.5 Media Relationships

| Source | Target | Cardinality | Description |
|--------|--------|-------------|-------------|
| media_files | media_thumbnails | 1:N | Media thumbnails |
| media_files | media_processing_jobs | 1:N | Media processing jobs |
| media_files | similarity_index | 1:1 | Media embeddings |

## 12. Index Strategy

### 12.1 Primary Indexes

| Table | Index Type | Columns | Purpose |
|-------|------------|---------|---------|
| users | Primary Key | user_id | User identification |
| organizations | Primary Key | organization_id | Organization identification |
| collections | Primary Key | collection_id | Collection identification |
| records | Primary Key | record_id | Record identification |
| media_files | Primary Key | media_id | Media identification |

### 12.2 Unique Indexes

| Table | Index Name | Columns | Purpose |
|-------|------------|---------|---------|
| users | idx_users_email | email | Email uniqueness |
| organizations | idx_orgs_slug | slug | Organization slug uniqueness |
| collection_permissions | idx_coll_perms_unique | collection_id, user_id | Unique user permissions |
| collection_tags | idx_coll_tags_unique | collection_id, tag_name, tag_value | Unique tags |

### 12.3 Foreign Key Indexes

| Table | Column | Referenced Table | Referenced Column |
|-------|--------|------------------|-------------------|
| user_sessions | user_id | users | user_id |
| organization_members | organization_id | organizations | organization_id |
| organization_members | user_id | users | user_id |
| collections | organization_id | organizations | organization_id |
| records | collection_id | collections | collection_id |
| records | organization_id | organizations | organization_id |
| media_files | organization_id | organizations | organization_id |

### 12.4 Full-Text Search Indexes

| Table | Index Name | Columns | Method |
|-------|------------|---------|--------|
| search_index | idx_search_fulltext | full_text_vector | GIN |

### 12.5 Spatial Indexes

| Table | Index Name | Columns | Method |
|-------|------------|---------|--------|
| search_index | idx_search_geographic | geographic_location | GIST |

### 12.6 Vector Indexes

| Table | Index Name | Columns | Method |
|-------|------------|---------|--------|
| similarity_index | idx_similarity_embedding | embedding_vector | IVFFlat |

## 13. Data Retention Strategy

### 13.1 Active Data
- Users: Indefinite (with soft delete)
- Organizations: Indefinite (with soft delete)
- Collections: Indefinite (with soft delete)
- Records: Indefinite (with soft delete)
- Media: Indefinite (with soft delete)

### 13.2 Historical Data
- Audit logs: 7 years (compliance)
- Search analytics: 2 years (analytics)
- Session history: 90 days (security)
- Processing jobs: 30 days (operations)

### 13.3 Archive Data
- Deleted records: 1 year (recovery)
- Old thumbnails: Indefinite (storage optimization)
- Processed media: Indefinite (primary storage)

## 14. Data Growth Estimates

### 14.1 Per Organization

| Data Type | Initial | Annual Growth | 5-Year Total |
|-----------|---------|---------------|--------------|
| Users | 1 | 10-50 | 50-250 |
| Collections | 10 | 100-500 | 500-2,500 |
| Records | 100 | 1,000-5,000 | 5,000-25,000 |
| Media Files | 100 | 1,000-5,000 | 5,000-25,000 |
| Audit Logs | 1,000 | 10,000-50,000 | 50,000-250,000 |
| Notifications | 100 | 1,000-5,000 | 5,000-25,000 |

### 14.2 Storage Growth

| Data Type | Initial | Annual Growth | 5-Year Total |
|-----------|---------|---------------|--------------|
| Metadata | 10 MB | 100 MB | 500 MB |
| Text Data | 50 MB | 1 GB | 5 GB |
| Media Files | 100 MB | 50 GB | 250 GB |
| Search Index | 10 MB | 10 GB | 50 GB |
| Total | 170 MB | 61 GB | 305 GB |

---

**Version**: 1.0  
**Last Updated**: December 28, 2026  
**Next Review**: January 5, 2027
