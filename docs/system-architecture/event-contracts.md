# Event Contracts

## 1. Overview

This document defines all Kafka event contracts for EchoArchive, including event schemas, topics, and consumers. Events enable asynchronous processing, decoupling of services, and real-time data synchronization.

## 2. Event Architecture

### 2.1 Kafka Infrastructure

| Component | Configuration |
|-----------|---------------|
| Broker | 3-node cluster |
| Replication | 3 replicas |
| Partitions | 12 partitions per topic |
| Retention | 7 days (default), 90 days (audit) |
| Compression | Snappy |
| Message Size | 10 MB max |

### 2.2 Event Categories

| Category | Topics | Purpose |
|----------|--------|---------|
| User | 5 | User lifecycle events |
| Organization | 6 | Organization lifecycle events |
| Collection | 4 | Collection management events |
| Record | 8 | Record lifecycle events |
| Media | 5 | Media processing events |
| Access | 4 | Permission and access events |
| Audit | 2 | Audit and compliance events |
| System | 3 | System-level events |

## 3. Event Naming Convention

### 3.1 Topic Naming
```
{domain}.{entity}.{event-type}
```

### 3.2 Event Naming
```
{Domain}.{Entity}.{EventName}Event
```

### 3.3 Examples
- `user.user.created`
- `organization.member.added`
- `collection.record.added`
- `record.status.changed`
- `media.processing.completed`

## 4. User Events

### 4.1 User Created Event

**Topic**: `user.user.created`  
**Event Type**: `User.UserCreatedEvent`

```json
{
  "eventId": "evt_abc123",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T10:30:00Z",
  "eventType": "User.UserCreatedEvent",
  "source": "user-service",
  "user": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com",
    "firstName": "John",
    "lastName": "Doe",
    "displayName": "John Doe",
    "avatarUrl": null,
    "bio": null,
    "timezone": "America/New_York",
    "language": "en",
    "isEmailVerified": false,
    "isEmailVerifiedAt": null
  },
  "metadata": {
    "ipAddress": "192.168.1.1",
    "userAgent": "Mozilla/5.0...",
    "registrationSource": "web",
    "referrer": null
  }
}
```

**Consumers**:
- `audit-service`: Log user creation
- `notification-service`: Send welcome email
- `analytics-service`: Track user acquisition

### 4.2 User Updated Event

**Topic**: `user.user.updated`  
**Event Type**: `User.UserUpdatedEvent`

```json
{
  "eventId": "evt_def456",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T11:00:00Z",
  "eventType": "User.UserUpdatedEvent",
  "source": "user-service",
  "user": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com",
    "firstName": "John",
    "lastName": "Doe",
    "displayName": "John Q. Doe",
    "avatarUrl": "https://cdn.example.com/avatars/123.jpg",
    "bio": "Senior archivist",
    "timezone": "America/Los_Angeles",
    "language": "en",
    "isEmailVerified": true,
    "isEmailVerifiedAt": "2024-01-15T11:00:00Z"
  },
  "changes": {
    "displayName": "John Doe → John Q. Doe",
    "avatarUrl": "null → https://cdn.example.com/avatars/123.jpg",
    "bio": "null → Senior archivist",
    "timezone": "America/New_York → America/Los_Angeles"
  }
}
```

### 4.3 User Auth Provider Added Event

**Topic**: `user.user.authProviderAdded`  
**Event Type**: `User.AuthProviderAddedEvent`

```json
{
  "eventId": "evt_ghi789",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T12:00:00Z",
  "eventType": "User.AuthProviderAddedEvent",
  "source": "user-service",
  "user": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com"
  },
  "authProvider": {
    "providerName": "google",
    "providerId": "123456789",
    "isPrimary": true
  }
}
```

### 4.4 User Session Created Event

**Topic**: `user.session.created`  
**Event Type**: `User.SessionCreatedEvent`

```json
{
  "eventId": "evt_jkl012",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T14:30:00Z",
  "eventType": "User.SessionCreatedEvent",
  "source": "auth-service",
  "user": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com"
  },
  "session": {
    "sessionId": "sess_mno345",
    "ipAddress": "192.168.1.1",
    "userAgent": "Mozilla/5.0...",
    "deviceType": "desktop",
    "tokenExpiry": "2024-01-16T14:30:00Z"
  }
}
```

**Consumers**:
- `audit-service`: Security audit
- `notification-service`: Alert on new device login

### 4.5 User Deleted Event

**Topic**: `user.user.deleted`  
**Event Type**: `User.UserDeletedEvent`

```json
{
  "eventId": "evt_pqr678",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T16:00:00Z",
  "eventType": "User.UserDeletedEvent",
  "source": "user-service",
  "user": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com"
  },
  "deletionReason": "user_request",
  "deletedBy": {
    "userId": "550e8400-e29b-41d4-a716-446655440001",
    "email": "admin@example.com"
  }
}
```

## 5. Organization Events

### 5.1 Organization Created Event

**Topic**: `organization.organization.created`  
**Event Type**: `Organization.OrganizationCreatedEvent`

```json
{
  "eventId": "evt_stu901",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T10:35:00Z",
  "eventType": "Organization.OrganizationCreatedEvent",
  "source": "organization-service",
  "organization": {
    "organizationId": "550e8400-e29b-41d4-a716-446655440001",
    "name": "National Digital Heritage Foundation",
    "slug": "national-digital-heritage-foundation",
    "description": "Preserving digital cultural heritage",
    "websiteUrl": "https://example.org",
    "contactEmail": "contact@example.org",
    "isVerified": false,
    "plan": "free",
    "maxMembers": 5,
    "maxCollections": 10,
    "maxStorageGb": 10,
    "storageUsedGb": 0
  },
  "owner": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com"
  }
}
```

**Consumers**:
- `notification-service`: Notify owner
- `audit-service`: Log organization creation
- `billing-service`: Set up billing account

### 5.2 Member Added Event

**Topic**: `organization.member.added`  
**Event Type**: `Organization.MemberAddedEvent`

```json
{
  "eventId": "evt_vwx234",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T11:00:00Z",
  "eventType": "Organization.MemberAddedEvent",
  "source": "organization-service",
  "organization": {
    "organizationId": "550e8400-e29b-41d4-a716-446655440001",
    "name": "National Digital Heritage Foundation"
  },
  "member": {
    "userId": "550e8400-e29b-41d4-a716-446655440002",
    "email": "jane.smith@example.com",
    "role": "curator"
  },
  "invitedBy": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com"
  }
}
```

**Consumers**:
- `notification-service`: Send invitation email
- `search-service`: Update search index

### 5.3 Member Role Updated Event

**Topic**: `organization.member.roleUpdated`  
**Event Type**: `Organization.MemberRoleUpdatedEvent`

```json
{
  "eventId": "evt_yza567",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T12:00:00Z",
  "eventType": "Organization.MemberRoleUpdatedEvent",
  "source": "organization-service",
  "organization": {
    "organizationId": "550e8400-e29b-41d4-a716-446655440001",
    "name": "National Digital Heritage Foundation"
  },
  "member": {
    "userId": "550e8400-e29b-41d4-a716-446655440002",
    "email": "jane.smith@example.com",
    "role": "admin"
  },
  "previousRole": "curator",
  "updatedBy": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com"
  }
}
```

**Consumers**:
- `access-service`: Update permissions
- `audit-service`: Log role change

### 5.4 Organization Plan Updated Event

**Topic**: `organization.plan.updated`  
**Event Type**: `Organization.PlanUpdatedEvent`

```json
{
  "eventId": "evt_bcd890",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T13:00:00Z",
  "eventType": "Organization.PlanUpdatedEvent",
  "source": "billing-service",
  "organization": {
    "organizationId": "550e8400-e29b-41d4-a716-446655440001",
    "name": "National Digital Heritage Foundation"
  },
  "previousPlan": "free",
  "newPlan": "professional",
  "previousLimits": {
    "maxMembers": 5,
    "maxCollections": 10,
    "maxStorageGb": 10
  },
  "newLimits": {
    "maxMembers": 50,
    "maxCollections": 100,
    "maxStorageGb": 100
  }
}
```

**Consumers**:
- `organization-service`: Update organization limits
- `search-service`: Re-index with new permissions

### 5.5 Organization Verified Event

**Topic**: `organization.verified`  
**Event Type**: `Organization.VerifiedEvent`

```json
{
  "eventId": "evt_efg123",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T14:00:00Z",
  "eventType": "Organization.VerifiedEvent",
  "source": "verification-service",
  "organization": {
    "organizationId": "550e8400-e29b-41d4-a716-446655440001",
    "name": "National Digital Heritage Foundation",
    "isVerified": true,
    "verifiedAt": "2024-01-15T14:00:00Z"
  },
  "verifiedBy": {
    "userId": "550e8400-e29b-41d4-a716-446655440003",
    "email": "verifier@example.com"
  }
}
```

## 6. Collection Events

### 6.1 Collection Created Event

**Topic**: `collection.collection.created`  
**Event Type**: `Collection.CollectionCreatedEvent`

```json
{
  "eventId": "evt_hij456",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T10:40:00Z",
  "eventType": "Collection.CollectionCreatedEvent",
  "source": "collection-service",
  "collection": {
    "collectionId": "mno345",
    "organizationId": "550e8400-e29b-41d4-a716-446655440001",
    "parentCollectionId": null,
    "name": "Digital Photography Collection",
    "slug": "digital-photography-collection",
    "description": "Digitized photographs from the 1980s",
    "accessLevel": "organization",
    "license": "cc-by-4.0",
    "isPublic": false
  },
  "metadata": {
    "title": "Digital Photography Collection",
    "creator": "Various Photographers",
    "subject": "Photography",
    "date": "1980-1989"
  },
  "createdBy": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com"
  }
}
```

**Consumers**:
- `access-service`: Create default permissions
- `search-service`: Add to search index
- `audit-service`: Log collection creation

### 6.2 Collection Updated Event

**Topic**: `collection.collection.updated`  
**Event Type**: `Collection.CollectionUpdatedEvent`

```json
{
  "eventId": "evt_klm789",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T11:00:00Z",
  "eventType": "Collection.CollectionUpdatedEvent",
  "source": "collection-service",
  "collection": {
    "collectionId": "mno345",
    "organizationId": "550e8400-e29b-41d4-a716-446655440001",
    "name": "Digital Photography Collection (1980s)",
    "slug": "digital-photography-collection-1980s",
    "description": "Updated description",
    "accessLevel": "public",
    "isPublic": true
  },
  "changes": {
    "name": "Digital Photography Collection → Digital Photography Collection (1980s)",
    "slug": "digital-photography-collection → digital-photography-collection-1980s",
    "description": "Digitized photographs from the 1980s → Updated description",
    "accessLevel": "organization → public",
    "isPublic": "false → true"
  },
  "updatedBy": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com"
  }
}
```

**Consumers**:
- `search-service`: Re-index collection
- `notification-service`: Notify subscribers

### 6.3 Record Added to Collection Event

**Topic**: `collection.record.added`  
**Event Type**: `Collection.RecordAddedEvent`

```json
{
  "eventId": "evt_nop012",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T13:00:00Z",
  "eventType": "Collection.RecordAddedEvent",
  "source": "record-service",
  "collection": {
    "collectionId": "mno345",
    "name": "Digital Photography Collection"
  },
  "record": {
    "recordId": "yza901",
    "collectionId": "mno345",
    "organizationId": "550e8400-e29b-41d4-a716-446655440001",
    "title": "Sunset at Santa Monica Pier",
    "status": "published",
    "isPublic": true,
    "accessLevel": "public"
  },
  "addedBy": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com"
  }
}
```

**Consumers**:
- `search-service`: Add record to index
- `notification-service`: Notify collection subscribers

### 6.4 Collection Permission Added Event

**Topic**: `collection.permission.added`  
**Event Type**: `Collection.PermissionAddedEvent`

```json
{
  "eventId": "evt_qrs345",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T14:00:00Z",
  "eventType": "Collection.PermissionAddedEvent",
  "source": "access-service",
  "collection": {
    "collectionId": "mno345",
    "name": "Digital Photography Collection"
  },
  "user": {
    "userId": "550e8400-e29b-41d4-a716-446655440002",
    "email": "jane.smith@example.com",
    "role": "editor"
  },
  "grantedBy": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com"
  }
}
```

**Consumers**:
- `notification-service`: Notify user of access grant
- `search-service`: Update search permissions

## 7. Record Events

### 7.1 Record Created Event

**Topic**: `record.record.created`  
**Event Type**: `Record.RecordCreatedEvent`

```json
{
  "eventId": "evt_tuv678",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T13:00:00Z",
  "eventType": "Record.RecordCreatedEvent",
  "source": "record-service",
  "record": {
    "recordId": "yza901",
    "collectionId": "mno345",
    "organizationId": "550e8400-e29b-41d4-a716-446655440001",
    "title": "Sunset at Santa Monica Pier",
    "description": "Photograph of sunset, 1985",
    "status": "draft",
    "metadata": {
      "title": "Sunset at Santa Monica Pier",
      "creator": "John Smith",
      "date": "1985-06-15",
      "subject": "Landmarks; Sunsets"
    },
    "geographicLocation": {
      "type": "Point",
      "coordinates": [-118.4977, 34.0028]
    },
    "temporalCoverage": {
      "start": "1985-06-15",
      "end": "1985-06-15"
    },
    "isPublic": false,
    "accessLevel": "private"
  },
  "createdBy": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com"
  }
}
```

**Consumers**:
- `search-service`: Index record
- `audit-service`: Log creation

### 7.2 Record Updated Event

**Topic**: `record.record.updated`  
**Event Type**: `Record.RecordUpdatedEvent`

```json
{
  "eventId": "evt_wxy901",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T13:30:00Z",
  "eventType": "Record.RecordUpdatedEvent",
  "source": "record-service",
  "record": {
    "recordId": "yza901",
    "title": "Sunset at Santa Monica Pier (1985)",
    "description": "Updated description",
    "metadata": {
      "title": "Sunset at Santa Monica Pier (1985)",
      "creator": "John Smith"
    }
  },
  "changes": {
    "title": "Sunset at Santa Monica Pier → Sunset at Santa Monica Pier (1985)",
    "description": "Photograph of sunset, 1985 → Updated description"
  },
  "updatedBy": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com"
  }
}
```

### 7.3 Record Status Changed Event

**Topic**: `record.status.changed`  
**Event Type**: `Record.StatusChangedEvent`

```json
{
  "eventId": "evt_zab234",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T14:00:00Z",
  "eventType": "Record.StatusChangedEvent",
  "source": "record-service",
  "record": {
    "recordId": "yza901",
    "collectionId": "mno345",
    "organizationId": "550e8400-e29b-41d4-a716-446655440001",
    "title": "Sunset at Santa Monica Pier (1985)",
    "status": "published",
    "isPublic": true
  },
  "previousStatus": "draft",
  "newStatus": "published",
  "changedBy": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com"
  }
}
```

**Consumers**:
- `search-service`: Update search index
- `notification-service`: Notify subscribers
- `analytics-service`: Track publication metrics

### 7.4 Record Media Added Event

**Topic**: `record.media.added`  
**Event Type**: `Record.MediaAddedEvent`

```json
{
  "eventId": "evt_cde567",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T14:30:00Z",
  "eventType": "Record.MediaAddedEvent",
  "source": "record-service",
  "record": {
    "recordId": "yza901",
    "title": "Sunset at Santa Monica Pier (1985)"
  },
  "media": {
    "mediaId": "efg567",
    "fileName": "sunset-santa-monica.jpg",
    "fileType": "image/jpeg",
    "fileSizeBytes": 2048576,
    "position": 0,
    "isPrimary": true
  },
  "addedBy": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com"
  }
}
```

**Consumers**:
- `media-service`: Process media
- `search-service`: Add media metadata

### 7.5 Record Relationship Created Event

**Topic**: `record.relationship.created`  
**Event Type**: `Record.RelationshipCreatedEvent`

```json
{
  "eventId": "evt_fgh890",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T15:00:00Z",
  "eventType": "Record.RelationshipCreatedEvent",
  "source": "record-service",
  "record": {
    "recordId": "yza901",
    "title": "Sunset at Santa Monica Pier (1985)"
  },
  "relatedRecord": {
    "recordId": "klm123",
    "title": "Santa Monica Pier Aerial View"
  },
  "relationshipType": "related_to",
  "createdBy": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com"
  }
}
```

### 7.6 Record Access Requested Event

**Topic**: `record.access.requested`  
**Event Type**: `Record.AccessRequestedEvent`

```json
{
  "eventId": "evt_ijk123",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T15:30:00Z",
  "eventType": "Record.AccessRequestedEvent",
  "source": "record-service",
  "record": {
    "recordId": "yza901",
    "title": "Sunset at Santa Monica Pier (1985)",
    "accessLevel": "restricted"
  },
  "request": {
    "requestId": "nop345",
    "requestedBy": {
      "userId": "550e8400-e29b-41d4-a716-446655440002",
      "email": "jane.smith@example.com"
    },
    "requestedRole": "viewer",
    "justification": "Research purposes"
  }
}
```

**Consumers**:
- `notification-service`: Notify record owner
- `audit-service`: Log access request

### 7.7 Record Exported Event

**Topic**: `record.exported`  
**Event Type**: `Record.ExportedEvent`

```json
{
  "eventId": "evt_qrs678",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T16:00:00Z",
  "eventType": "Record.ExportedEvent",
  "source": "record-service",
  "record": {
    "recordId": "yza901",
    "title": "Sunset at Santa Monica Pier (1985)"
  },
  "export": {
    "exportId": "vwx901",
    "format": "json",
    "exportUrl": "https://cdn.example.com/exports/vwx901.json",
    "exportedAt": "2024-01-15T16:00:00Z"
  },
  "exportedBy": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com"
  }
}
```

### 7.8 Record Deleted Event

**Topic**: `record.record.deleted`  
**Event Type**: `Record.RecordDeletedEvent`

```json
{
  "eventId": "evt_yza234",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T17:00:00Z",
  "eventType": "Record.RecordDeletedEvent",
  "source": "record-service",
  "record": {
    "recordId": "yza901",
    "title": "Sunset at Santa Monica Pier (1985)",
    "deletedBy": {
      "userId": "550e8400-e29b-41d4-a716-446655440000",
      "email": "john.doe@example.com"
    },
    "deletionReason": "user_request"
  }
}
```

**Consumers**:
- `search-service`: Remove from index
- `media-service`: Soft delete media
- `audit-service`: Log deletion

## 8. Media Events

### 8.1 Media Uploaded Event

**Topic**: `media.media.uploaded`  
**Event Type**: `Media.MediaUploadedEvent`

```json
{
  "eventId": "evt_bcd567",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T16:00:00Z",
  "eventType": "Media.MediaUploadedEvent",
  "source": "media-service",
  "media": {
    "mediaId": "efg567",
    "organizationId": "550e8400-e29b-41d4-a716-446655440001",
    "fileName": "sunset-santa-monica.jpg",
    "fileType": "image/jpeg",
    "fileSizeBytes": 2048576,
    "fileFormat": "jpeg",
    "status": "uploaded"
  },
  "uploadedBy": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com"
  }
}
```

**Consumers**:
- `media-service`: Process media
- `analytics-service`: Track upload metrics

### 8.2 Media Processing Started Event

**Topic**: `media.processing.started`  
**Event Type**: `Media.ProcessingStartedEvent`

```json
{
  "eventId": "evt_efg890",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T16:00:05Z",
  "eventType": "Media.ProcessingStartedEvent",
  "source": "media-service",
  "media": {
    "mediaId": "efg567",
    "fileName": "sunset-santa-monica.jpg",
    "fileType": "image/jpeg"
  },
  "processingJob": {
    "jobId": "zab123",
    "jobType": "thumbnail",
    "progress": 0
  }
}
```

### 8.3 Media Processing Completed Event

**Topic**: `media.processing.completed`  
**Event Type**: `Media.ProcessingCompletedEvent`

```json
{
  "eventId": "evt_hij012",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T16:05:00Z",
  "eventType": "Media.ProcessingCompletedEvent",
  "source": "media-service",
  "media": {
    "mediaId": "efg567",
    "fileName": "sunset-santa-monica.jpg",
    "status": "available",
    "thumbnails": [
      {
        "sizeWidth": 100,
        "sizeHeight": 100,
        "url": "https://cdn.example.com/media/efg567/thumbnail-100x100.jpg"
      },
      {
        "sizeWidth": 500,
        "sizeHeight": 281,
        "url": "https://cdn.example.com/media/efg567/thumbnail-500x281.jpg"
      }
    ],
    "metadata": {
      "width": 1920,
      "height": 1080,
      "orientation": 1
    }
  },
  "processingJobs": [
    {
      "jobId": "zab123",
      "jobType": "thumbnail",
      "status": "completed"
    },
    {
      "jobId": "cde456",
      "jobType": "metadata_extract",
      "status": "completed"
    }
  ]
}
```

**Consumers**:
- `search-service`: Index media metadata
- `record-service`: Update record media list

### 8.4 Media Deleted Event

**Topic**: `media.media.deleted`  
**Event Type**: `Media.MediaDeletedEvent`

```json
{
  "eventId": "evt_klm345",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T17:00:00Z",
  "eventType": "Media.MediaDeletedEvent",
  "source": "media-service",
  "media": {
    "mediaId": "efg567",
    "fileName": "sunset-santa-monica.jpg",
    "deletedBy": {
      "userId": "550e8400-e29b-41d4-a716-446655440000",
      "email": "john.doe@example.com"
    },
    "deletionReason": "user_request"
  }
}
```

## 9. Access Events

### 9.1 Permission Granted Event

**Topic**: `access.permission.granted`  
**Event Type**: `Access.PermissionGrantedEvent`

```json
{
  "eventId": "evt_nop678",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T10:45:00Z",
  "eventType": "Access.PermissionGrantedEvent",
  "source": "access-service",
  "permission": {
    "permissionId": "jkl012",
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "resourceType": "collection",
    "resourceId": "mno345",
    "permissionType": "admin",
    "grantedBy": "550e8400-e29b-41d4-a716-446655440000",
    "grantedAt": "2024-01-15T10:45:00Z"
  },
  "resource": {
    "resourceType": "collection",
    "resourceId": "mno345",
    "resourceName": "Digital Photography Collection"
  }
}
```

**Consumers**:
- `notification-service`: Notify user
- `search-service`: Update search permissions

### 9.2 Access Request Approved Event

**Topic**: `access.request.approved`  
**Event Type**: `Access.RequestApprovedEvent`

```json
{
  "eventId": "evt_qrs901",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T16:00:00Z",
  "eventType": "Access.RequestApprovedEvent",
  "source": "access-service",
  "request": {
    "requestId": "nop345",
    "recordId": "yza901",
    "requestedBy": {
      "userId": "550e8400-e29b-41d4-a716-446655440002",
      "email": "jane.smith@example.com"
    },
    "requestedRole": "viewer",
    "approvedBy": {
      "userId": "550e8400-e29b-41d4-a716-446655440000",
      "email": "john.doe@example.com"
    },
    "approvedAt": "2024-01-15T16:00:00Z"
  },
  "record": {
    "recordId": "yza901",
    "title": "Sunset at Santa Monica Pier (1985)"
  }
}
```

**Consumers**:
- `notification-service`: Notify requester
- `search-service`: Update search permissions

## 10. Audit Events

### 10.1 Audit Log Created Event

**Topic**: `audit.log.created`  
**Event Type**: `Audit.LogCreatedEvent`

```json
{
  "eventId": "evt_tuv234",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T10:30:00Z",
  "eventType": "Audit.LogCreatedEvent",
  "source": "audit-service",
  "auditLog": {
    "auditId": "uvw567",
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "organizationId": "550e8400-e29b-41d4-a716-446655440001",
    "action": "login",
    "actionCategory": "user",
    "resourceType": "user",
    "resourceId": "550e8400-e29b-41d4-a716-446655440000",
    "ipAddress": "192.168.1.1",
    "userAgent": "Mozilla/5.0...",
    "severity": "info"
  }
}
```

**Consumers**:
- `audit-service`: Log to permanent storage
- `security-service`: Monitor suspicious activity

### 10.2 Security Event Event

**Topic**: `audit.security.event`  
**Event Type**: `Audit.SecurityEvent`

```json
{
  "eventId": "evt_wxy890",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T14:30:00Z",
  "eventType": "Audit.SecurityEvent",
  "source": "auth-service",
  "securityEvent": {
    "eventId": "zab123",
    "eventType": "failed_login",
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "ipAddress": "192.168.1.100",
    "userAgent": "Mozilla/5.0...",
    "details": {
      "attemptedEmail": "john.doe@example.com",
      "failureReason": "invalid_password"
    },
    "severity": "warning",
    "riskLevel": "low"
  }
}
```

**Consumers**:
- `security-service`: Monitor for attacks
- `notification-service`: Alert on suspicious activity

## 11. System Events

### 11.1 Service Health Event

**Topic**: `system.health.event`  
**Event Type**: `System.HealthEvent`

```json
{
  "eventId": "evt_cde456",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T12:00:00Z",
  "eventType": "System.HealthEvent",
  "source": "health-monitor",
  "service": "user-service",
  "status": "healthy",
  "metrics": {
    "cpuUsage": 45.2,
    "memoryUsage": 62.5,
    "requestCount": 1250,
    "errorRate": 0.02,
    "avgResponseTime": 125
  },
  "timestamp": "2024-01-15T12:00:00Z"
}
```

**Consumers**:
- `monitoring-service`: Update dashboards
- `alerting-service`: Trigger alerts if needed

### 11.2 Data Export Completed Event

**Topic**: `system.export.completed`  
**Event Type**: `System.ExportCompletedEvent`

```json
{
  "eventId": "evt_fgh789",
  "eventVersion": "1.0",
  "eventTime": "2024-01-15T18:00:00Z",
  "eventType": "System.ExportCompletedEvent",
  "source": "export-service",
  "export": {
    "exportId": "abc123",
    "exportType": "backup",
    "format": "json",
    "exportUrl": "https://cdn.example.com/backups/abc123.json",
    "exportedAt": "2024-01-15T18:00:00Z",
    "sizeBytes": 104857600,
    "recordsCount": 50000
  },
  "requestedBy": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com"
  }
}
```

## 12. Event Processing Patterns

### 12.1 Event Consumer Configuration

```yaml
# kafka-consumers.yml
consumers:
  - name: audit-consumer
    topic: audit.log.created
    groupId: audit-service
    autoOffsetReset: earliest
    enableAutoCommit: false
    maxPollRecords: 100
    
  - name: search-indexer
    topic: record.record.created
    groupId: search-service
    autoOffsetReset: latest
    enableAutoCommit: true
    
  - name: notification-consumer
    topic: user.user.created
    groupId: notification-service
    autoOffsetReset: earliest
    maxPollRecords: 50
```

### 12.2 Event Processing Flow

```
┌─────────────────────────────────────────────────────────────────────┐
│                        Event Processing Flow                     │
├─────────────────────────────────────────────────────────────────────┤
│  ┌──────────────┐        ┌──────────────┐        ┌──────────────┐  │
│  │   Producer   │ ──────>│   Kafka      │ ──────>│   Consumer   │  │
│  │   Service    │        │   Cluster    │        │   Service    │  │
│  └──────────────┘        └──────────────┘        └──────────────┘  │
│           │                        │                        │      │
│           ▼                        ▼                        ▼      │
│  ┌──────────────┐        ┌──────────────┐        ┌──────────────┐  │
│  │   Retry      │        │   Dead Letter│        │   Monitor    │  │
│  │   Queue      │        │   Queue      │        │   Dashboard  │  │
│  └──────────────┘        └──────────────┘        └──────────────┘  │
└─────────────────────────────────────────────────────────────────────┘
```

### 12.3 Retry Policy

| Retry Count | Delay | Max Retry |
|-------------|-------|-----------|
| 1 | 1 second | 3 retries |
| 2 | 5 seconds | exponential backoff |
| 3 | 25 seconds | dead letter queue |
| 4+ | N/A | manual intervention |

## 13. Event Versioning

### 13.1 Version Strategy

| Version | Compatibility | Description |
|---------|---------------|-------------|
| v1.0 | Backward compatible | Initial release |
| v1.1 | Forward compatible | Added optional fields |
| v2.0 | Breaking change | Major schema changes |

### 13.2 Version Header

```
X-Event-Version: 1.0
```

## 14. Event Schema Registry

### 14.1 Schema Storage

| Component | Storage | Format |
|-----------|---------|--------|
| Event Schemas | Confluent Schema Registry | Avro |
| Event Examples | Git repository | JSON |
| API Documentation | OpenAPI | YAML |

### 14.2 Schema Validation

```json
// Example schema for UserCreatedEvent
{
  "type": "record",
  "name": "UserCreatedEvent",
  "namespace": "com.echoarchive.events.user",
  "fields": [
    {
      "name": "eventId",
      "type": "string"
    },
    {
      "name": "eventVersion",
      "type": "string"
    },
    {
      "name": "eventTime",
      "type": {
        "type": "long",
        "logicalType": "timestamp-millis"
      }
    },
    {
      "name": "eventType",
      "type": "string"
    },
    {
      "name": "source",
      "type": "string"
    },
    {
      "name": "user",
      "type": {
        "type": "record",
        "name": "User",
        "fields": [
          {"name": "userId", "type": "string"},
          {"name": "email", "type": "string"},
          {"name": "firstName", "type": ["null", "string"], "default": null},
          {"name": "lastName", "type": ["null", "string"], "default": null},
          {"name": "displayName", "type": ["null", "string"], "default": null}
        ]
      }
    }
  ]
}
```

---

**Version**: 1.0  
**Last Updated**: December 28, 2026  
**Next Review**: January 5, 2027
