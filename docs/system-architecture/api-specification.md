# API Specification

## 1. Overview

This document defines the complete REST API specification for the EchoArchive platform, following REST conventions, OpenAPI 3.0 standards, and API design best practices.

## 2. API Design Principles

### 2.1 REST Principles
- **Resource-based**: All endpoints represent resources
- **HTTP Methods**: Use appropriate HTTP verbs (GET, POST, PUT, PATCH, DELETE)
- **Stateless**: No server-side session state
- **HATEOAS**: Include links in responses for navigation
- **Consistent**: Uniform interface across all endpoints

### 2.2 API Versioning
- **Version Format**: `/api/v{major}`
- **Current Version**: `/api/v1`
- **Deprecation**: 12-month deprecation period
- **Breaking Changes**: Major version increment

### 2.3 Response Format
```json
{
  "data": {},           // Response data
  "meta": {             // Metadata (pagination, totals, etc.)
    "total": 100,
    "page": 1,
    "pageSize": 20,
    "totalPages": 5
  },
  "links": {            // Hypermedia links
    "self": "/api/v1/users",
    "first": "/api/v1/users?page=1",
    "last": "/api/v1/users?page=5"
  },
  "errors": []          // Error information (if any)
}
```

## 3. Authentication & Authorization

### 3.1 Authentication Methods

#### User Authentication (JWT)
```
POST /api/v1/auth/login
POST /api/v1/auth/register
POST /api/v1/auth/refresh
POST /api/v1/auth/logout
```

**Request Headers**:
```
Authorization: Bearer {access_token}
```

**Response**:
```json
{
  "data": {
    "access_token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refresh_token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "expires_in": 86400,
    "token_type": "Bearer"
  },
  "meta": {}
}
```

#### API Key Authentication
```
Header: X-API-Key: {api_key}
```

### 3.2 Authorization Scopes

| Scope | Description |
|-------|-------------|
| `user:read` | Read user profile information |
| `user:write` | Update user profile |
| `org:read` | Read organization information |
| `org:write` | Update organization |
| `collection:read` | Read collections |
| `collection:write` | Create/update collections |
| `record:read` | Read records |
| `record:write` | Create/update records |
| `media:read` | Read media |
| `media:write` | Upload/modify media |
| `admin:read` | Read administrative data |
| `admin:write` | Administrative operations |

## 4. User Management API

### 4.1 User Registration

**Endpoint**: `POST /api/v1/users/register`

**Description**: Register a new user account

**Request Body**:
```json
{
  "email": "john.doe@example.com",
  "password": "SecurePassword123!",
  "firstName": "John",
  "lastName": "Doe",
  "displayName": "John Doe"
}
```

**Response**:
```json
{
  "data": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com",
    "firstName": "John",
    "lastName": "Doe",
    "displayName": "John Doe",
    "createdAt": "2024-01-15T10:30:00Z"
  },
  "meta": {}
}
```

**Status Codes**:
- `201 Created`: User registered successfully
- `400 Bad Request`: Invalid input
- `409 Conflict`: Email already exists

### 4.2 User Login

**Endpoint**: `POST /api/v1/auth/login`

**Description**: Authenticate user and obtain tokens

**Request Body**:
```json
{
  "email": "john.doe@example.com",
  "password": "SecurePassword123!"
}
```

**Response**:
```json
{
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "expiresIn": 86400,
    "tokenType": "Bearer"
  },
  "meta": {}
}
```

**Status Codes**:
- `200 OK`: Login successful
- `401 Unauthorized`: Invalid credentials
- `403 Forbidden`: Account disabled

### 4.3 User Profile

**Endpoint**: `GET /api/v1/users/{userId}`

**Description**: Get user profile information

**Headers**:
```
Authorization: Bearer {access_token}
```

**Response**:
```json
{
  "data": {
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "email": "john.doe@example.com",
    "firstName": "John",
    "lastName": "Doe",
    "displayName": "John Doe",
    "avatarUrl": "https://cdn.example.com/avatars/123.jpg",
    "bio": "Digital archivist",
    "timezone": "America/New_York",
    "language": "en",
    "lastLogin": "2024-01-15T14:30:00Z",
    "createdAt": "2024-01-15T10:30:00Z"
  },
  "meta": {}
}
```

**Status Codes**:
- `200 OK`: Success
- `404 Not Found`: User not found

**Endpoint**: `PUT /api/v1/users/{userId}`

**Description**: Update user profile

**Request Body**:
```json
{
  "firstName": "John",
  "lastName": "Doe",
  "displayName": "John Q. Doe",
  "bio": "Senior digital archivist with 10+ years experience",
  "timezone": "America/Los_Angeles",
  "language": "en"
}
```

**Response**: Same as GET

**Status Codes**:
- `200 OK`: Update successful
- `400 Bad Request`: Invalid input
- `404 Not Found`: User not found
- `409 Conflict`: Email already in use

### 4.4 User Preferences

**Endpoint**: `GET /api/v1/users/{userId}/preferences`

**Description**: Get user preferences

**Response**:
```json
{
  "data": {
    "theme": "dark",
    "notificationEmail": true,
    "notificationPush": false,
    "defaultLocale": "en-US",
    "defaultCurrency": "USD"
  },
  "meta": {}
}
```

**Endpoint**: `PUT /api/v1/users/{userId}/preferences`

**Description**: Update user preferences

**Request Body**:
```json
{
  "theme": "dark",
  "notificationEmail": false,
  "defaultLocale": "fr-FR"
}
```

### 4.5 Password Management

**Endpoint**: `POST /api/v1/auth/forgot-password`

**Description**: Request password reset

**Request Body**:
```json
{
  "email": "john.doe@example.com"
}
```

**Status Codes**:
- `200 OK`: Reset email sent
- `404 Not Found`: Email not registered (security)

**Endpoint**: `POST /api/v1/auth/reset-password`

**Description**: Reset password with token

**Request Body**:
```json
{
  "token": "reset-token-here",
  "password": "NewSecurePassword123!"
}
```

**Endpoint**: `POST /api/v1/users/{userId}/change-password`

**Description**: Change password (authenticated)

**Request Body**:
```json
{
  "currentPassword": "OldPassword123!",
  "newPassword": "NewSecurePassword123!"
}
```

### 4.6 User Sessions

**Endpoint**: `GET /api/v1/users/{userId}/sessions`

**Description**: List user's active sessions

**Response**:
```json
{
  "data": [
    {
      "sessionId": "abc123",
      "ipAddress": "192.168.1.1",
      "userAgent": "Mozilla/5.0...",
      "deviceType": "desktop",
      "isActive": true,
      "createdAt": "2024-01-15T10:30:00Z",
      "lastUsedAt": "2024-01-15T14:30:00Z"
    }
  ],
  "meta": {
    "total": 1
  }
}
```

**Endpoint**: `DELETE /api/v1/users/{userId}/sessions/{sessionId}`

**Description**: Revoke specific session

### 4.7 User Audit Log

**Endpoint**: `GET /api/v1/users/{userId}/audit`

**Description**: Get user's audit log

**Query Parameters**:
```
?start=2024-01-01&end=2024-12-31&limit=50
```

## 5. Organization Management API

### 5.1 Organization Creation

**Endpoint**: `POST /api/v1/organizations`

**Description**: Create a new organization

**Request Body**:
```json
{
  "name": "National Digital Heritage Foundation",
  "description": "A non-profit dedicated to preserving digital cultural heritage",
  "websiteUrl": "https://example.org",
  "contactEmail": "contact@example.org"
}
```

**Response**:
```json
{
  "data": {
    "organizationId": "550e8400-e29b-41d4-a716-446655440001",
    "name": "National Digital Heritage Foundation",
    "slug": "national-digital-heritage-foundation",
    "description": "A non-profit dedicated to preserving digital cultural heritage",
    "websiteUrl": "https://example.org",
    "contactEmail": "contact@example.org",
    "isVerified": false,
    "is_active": true,
    "plan": "free",
    "maxMembers": 5,
    "maxCollections": 10,
    "maxStorageGb": 10,
    "storageUsedGb": 0,
    "createdAt": "2024-01-15T10:30:00Z"
  },
  "meta": {}
}
```

### 5.2 Organization List

**Endpoint**: `GET /api/v1/organizations`

**Description**: List organizations (for user)

**Response**:
```json
{
  "data": [
    {
      "organizationId": "550e8400-e29b-41d4-a716-446655440001",
      "name": "National Digital Heritage Foundation",
      "slug": "national-digital-heritage-foundation",
      "description": "A non-profit dedicated to preserving digital cultural heritage",
      "isVerified": false,
      "plan": "free",
      "role": "owner"
    }
  ],
  "meta": {
    "total": 1
  }
}
```

### 5.3 Organization Details

**Endpoint**: `GET /api/v1/organizations/{organizationId}`

**Description**: Get organization details

**Response**: Same as creation response

**Endpoint**: `PUT /api/v1/organizations/{organizationId}`

**Description**: Update organization

**Request Body**:
```json
{
  "name": "National Digital Heritage Foundation",
  "description": "Updated description",
  "websiteUrl": "https://example.org",
  "contactEmail": "newcontact@example.org"
}
```

### 5.4 Organization Members

**Endpoint**: `GET /api/v1/organizations/{organizationId}/members`

**Description**: List organization members

**Response**:
```json
{
  "data": [
    {
      "memberId": "abc123",
      "userId": "550e8400-e29b-41d4-a716-446655440000",
      "email": "john.doe@example.com",
      "firstName": "John",
      "lastName": "Doe",
      "displayName": "John Doe",
      "role": "owner",
      "joinedAt": "2024-01-15T10:30:00Z",
      "lastActiveAt": "2024-01-15T14:30:00Z",
      "isActive": true
    }
  ],
  "meta": {
    "total": 1
  }
}
```

**Endpoint**: `POST /api/v1/organizations/{organizationId}/members`

**Description**: Invite member to organization

**Request Body**:
```json
{
  "email": "jane.smith@example.com",
  "role": "curator"
}
```

**Response**:
```json
{
  "data": {
    "invitationId": "def456",
    "email": "jane.smith@example.com",
    "role": "curator",
    "status": "pending",
    "createdAt": "2024-01-15T15:00:00Z"
  },
  "meta": {}
}
```

**Endpoint**: `PUT /api/v1/organizations/{organizationId}/members/{memberId}`

**Description**: Update member role

**Request Body**:
```json
{
  "role": "admin"
}
```

**Endpoint**: `DELETE /api/v1/organizations/{organizationId}/members/{memberId}`

**Description**: Remove member from organization

### 5.5 Organization Settings

**Endpoint**: `GET /api/v1/organizations/{organizationId}/settings`

**Description**: Get organization settings

**Response**:
```json
{
  "data": {
    "defaultCollectionAccess": "private",
    "defaultRecordAccess": "private",
    "defaultLicense": "cc-by-4.0",
    "enableAuditing": true,
    "enableNotifications": true
  },
  "meta": {}
}
```

**Endpoint**: `PUT /api/v1/organizations/{organizationId}/settings`

**Description**: Update organization settings

**Request Body**:
```json
{
  "defaultCollectionAccess": "organization",
  "defaultLicense": "cc0-1.0"
}
```

### 5.6 Organization API Keys

**Endpoint**: `GET /api/v1/organizations/{organizationId}/api-keys`

**Description**: List organization API keys

**Response**:
```json
{
  "data": [
    {
      "apiKeyId": "ghi789",
      "name": "Production API Key",
      "keyPrefix": "echo_prod_",
      "scopes": ["read", "write", "admin"],
      "isActive": true,
      "createdAt": "2024-01-15T10:00:00Z",
      "lastUsedAt": "2024-01-15T14:30:00Z"
    }
  ],
  "meta": {
    "total": 1
  }
}
```

**Endpoint**: `POST /api/v1/organizations/{organizationId}/api-keys`

**Description**: Create new API key

**Request Body**:
```json
{
  "name": "Mobile App API Key",
  "scopes": ["read", "write"]
}
```

**Response**:
```json
{
  "data": {
    "apiKeyId": "jkl012",
    "key": "echo_prod_abc123xyz789secretkeyhere",
    "name": "Mobile App API Key",
    "keyPrefix": "echo_prod_",
    "scopes": ["read", "write"],
    "isActive": true,
    "createdAt": "2024-01-15T16:00:00Z"
  },
  "meta": {}
}
```

**Note**: The full API key is only shown once on creation.

### 5.7 Organization Statistics

**Endpoint**: `GET /api/v1/organizations/{organizationId}/statistics`

**Description**: Get organization statistics

**Response**:
```json
{
  "data": {
    "totalMembers": 15,
    "totalCollections": 42,
    "totalRecords": 1250,
    "totalMediaFiles": 850,
    "totalStorageUsedGb": 2.5,
    "storageLimitGb": 10,
    "monthlyActiveUsers": 35,
    "recentActivity": {
      "recordsCreated": 12,
      "mediaUploaded": 8,
      "collectionsCreated": 2
    }
  },
  "meta": {}
}
```

## 6. Collection Management API

### 6.1 Collection Creation

**Endpoint**: `POST /api/v1/collections`

**Description**: Create a new collection

**Request Body**:
```json
{
  "organizationId": "550e8400-e29b-41d4-a716-446655440001",
  "name": "Digital Photography Collection",
  "description": "A collection of digitized photographs from the 1980s",
  "parentCollectionId": "parent-uuid-here",
  "metadata": {
    "title": "Digital Photography Collection",
    "creator": "Various Photographers",
    "subject": "Photography",
    "description": "A collection of digitized photographs from the 1980s",
    "date": "1980-1989",
    "language": ["en"],
    "type": "collection"
  },
  "accessLevel": "organization",
  "license": "cc-by-4.0"
}
```

**Response**:
```json
{
  "data": {
    "collectionId": "mno345",
    "organizationId": "550e8400-e29b-41d4-a716-446655440001",
    "parentCollectionId": null,
    "name": "Digital Photography Collection",
    "slug": "digital-photography-collection",
    "description": "A collection of digitized photographs from the 1980s",
    "metadata": {
      "title": "Digital Photography Collection",
      "creator": "Various Photographers",
      "subject": "Photography"
    },
    "accessLevel": "organization",
    "license": "cc-by-4.0",
    "isPublic": false,
    "createdAt": "2024-01-15T10:30:00Z",
    "createdBy": "550e8400-e29b-41d4-a716-446655440000"
  },
  "meta": {}
}
```

### 6.2 Collection List

**Endpoint**: `GET /api/v1/collections`

**Description**: List collections (with filtering)

**Query Parameters**:
```
?organizationId=abc123&parentCollectionId=def456&accessLevel=public&page=1&pageSize=20
```

**Response**:
```json
{
  "data": [
    {
      "collectionId": "mno345",
      "organizationId": "550e8400-e29b-41d4-a716-446655440001",
      "name": "Digital Photography Collection",
      "slug": "digital-photography-collection",
      "description": "A collection of digitized photographs from the 1980s",
      "accessLevel": "organization",
      "isPublic": false,
      "recordCount": 150,
      "mediaCount": 150
    }
  ],
  "meta": {
    "total": 1,
    "page": 1,
    "pageSize": 20,
    "totalPages": 1
  }
}
```

### 6.3 Collection Details

**Endpoint**: `GET /api/v1/collections/{collectionId}`

**Description**: Get collection details

**Response**: Same as creation response with additional fields

**Endpoint**: `PUT /api/v1/collections/{collectionId}`

**Description**: Update collection

**Request Body**:
```json
{
  "name": "Digital Photography Collection (1980s)",
  "description": "Updated description",
  "metadata": {
    "title": "Digital Photography Collection (1980s)"
  },
  "accessLevel": "public"
}
```

### 6.4 Collection Hierarchy

**Endpoint**: `GET /api/v1/collections/{collectionId}/ancestors`

**Description**: Get collection's ancestor hierarchy

**Response**:
```json
{
  "data": [
    {
      "collectionId": "ghi789",
      "name": "Historical Collections",
      "slug": "historical-collections",
      "depth": 0
    },
    {
      "collectionId": "mno345",
      "name": "Digital Photography Collection",
      "slug": "digital-photography-collection",
      "depth": 1
    }
  ],
  "meta": {
    "total": 2
  }
}
```

**Endpoint**: `GET /api/v1/collections/{collectionId}/descendants`

**Description**: Get collection's descendant hierarchy

### 6.5 Collection Permissions

**Endpoint**: `GET /api/v1/collections/{collectionId}/permissions`

**Description**: Get collection permissions

**Response**:
```json
{
  "data": [
    {
      "permissionId": "jkl012",
      "userId": "550e8400-e29b-41d4-a716-446655440000",
      "email": "john.doe@example.com",
      "firstName": "John",
      "lastName": "Doe",
      "role": "owner",
      "grantedBy": "550e8400-e29b-41d4-a716-446655440000",
      "grantedAt": "2024-01-15T10:30:00Z",
      "isActive": true
    }
  ],
  "meta": {
    "total": 1
  }
}
```

**Endpoint**: `POST /api/v1/collections/{collectionId}/permissions`

**Description**: Add collection permission

**Request Body**:
```json
{
  "userId": "550e8400-e29b-41d4-a716-446655440002",
  "role": "editor"
}
```

**Endpoint**: `PUT /api/v1/collections/{collectionId}/permissions/{permissionId}`

**Description**: Update collection permission

**Request Body**:
```json
{
  "role": "manager"
}
```

**Endpoint**: `DELETE /api/v1/collections/{collectionId}/permissions/{permissionId}`

**Description**: Remove collection permission

### 6.6 Collection Tags

**Endpoint**: `GET /api/v1/collections/{collectionId}/tags`

**Description**: Get collection tags

**Response**:
```json
{
  "data": [
    {
      "tagId": "pqr123",
      "tagName": "decade",
      "tagValue": "1980s",
      "isSystemTag": false,
      "createdAt": "2024-01-15T11:00:00Z"
    },
    {
      "tagId": "stu456",
      "tagName": "format",
      "tagValue": "digital",
      "isSystemTag": false,
      "createdAt": "2024-01-15T11:00:00Z"
    }
  ],
  "meta": {
    "total": 2
  }
}
```

**Endpoint**: `POST /api/v1/collections/{collectionId}/tags`

**Description**: Add collection tag

**Request Body**:
```json
{
  "tagName": "decade",
  "tagValue": "1990s"
}
```

**Endpoint**: `DELETE /api/v1/collections/{collectionId}/tags/{tagId}`

**Description**: Remove collection tag

### 6.7 Collection Statistics

**Endpoint**: `GET /api/v1/collections/{collectionId}/statistics`

**Description**: Get collection statistics

**Response**:
```json
{
  "data": {
    "totalRecords": 150,
    "totalMediaFiles": 150,
    "totalStorageBytes": 524288000,
    "lastUpdated": "2024-01-15T12:00:00Z",
    "uniqueViewers": 45
  },
  "meta": {}
}
```

### 6.8 Collection Export

**Endpoint**: `GET /api/v1/collections/{collectionId}/export`

**Description**: Export collection data

**Query Parameters**:
```
?format=json&includeMetadata=true&includeRecords=true
```

**Response**:
```json
{
  "data": {
    "exportId": "vwx678",
    "format": "json",
    "exportUrl": "https://cdn.example.com/exports/vwx678.json"
  },
  "meta": {}
}
```

**Status Codes**:
- `202 Accepted`: Export job queued
- `400 Bad Request`: Invalid export parameters

## 7. Record Management API

### 7.1 Record Creation

**Endpoint**: `POST /api/v1/records`

**Description**: Create a new archive record

**Request Body**:
```json
{
  "collectionId": "mno345",
  "organizationId": "550e8400-e29b-41d4-a716-446655440001",
  "title": "Sunset at Santa Monica Pier",
  "description": "Photograph of sunset at Santa Monica Pier, 1985",
  "metadata": {
    "title": "Sunset at Santa Monica Pier",
    "creator": "John Smith",
    "subject": "Landmarks; Sunsets",
    "description": "Photograph of sunset at Santa Monica Pier, 1985",
    "date": "1985-06-15",
    "type": "Image",
    "format": "JPEG",
    "identifier": "SMP-1985-001",
    "language": "en"
  },
  "geographicLocation": {
    "type": "Point",
    "coordinates": [-118.4977, 34.0028]
  },
  "temporalCoverage": {
    "start": "1985-06-15",
    "end": "1985-06-15"
  },
  "accessLevel": "private",
  "license": "cc-by-4.0"
}
```

**Response**:
```json
{
  "data": {
    "recordId": "yza901",
    "collectionId": "mno345",
    "organizationId": "550e8400-e29b-41d4-a716-446655440001",
    "title": "Sunset at Santa Monica Pier",
    "description": "Photograph of sunset at Santa Monica Pier, 1985",
    "status": "draft",
    "metadata": {
      "title": "Sunset at Santa Monica Pier",
      "creator": "John Smith",
      "date": "1985-06-15"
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
    "accessLevel": "private",
    "createdAt": "2024-01-15T13:00:00Z",
    "createdBy": "550e8400-e29b-41d4-a716-446655440000"
  },
  "meta": {}
}
```

### 7.2 Record List

**Endpoint**: `GET /api/v1/records`

**Description**: List records (with filtering)

**Query Parameters**:
```
?collectionId=mno345&status=published&accessLevel=public&query=sunset&page=1&pageSize=20
```

**Response**:
```json
{
  "data": [
    {
      "recordId": "yza901",
      "collectionId": "mno345",
      "title": "Sunset at Santa Monica Pier",
      "description": "Photograph of sunset at Santa Monica Pier, 1985",
      "status": "published",
      "isPublic": true,
      "accessLevel": "public",
      "mediaCount": 1,
      "createdAt": "2024-01-15T13:00:00Z"
    }
  ],
  "meta": {
    "total": 1,
    "page": 1,
    "pageSize": 20,
    "totalPages": 1
  }
}
```

### 7.3 Record Details

**Endpoint**: `GET /api/v1/records/{recordId}`

**Description**: Get record details

**Response**: Same as creation response with additional fields

**Endpoint**: `PUT /api/v1/records/{recordId}`

**Description**: Update record

**Request Body**: Same as creation with partial update support

**Endpoint**: `PATCH /api/v1/records/{recordId}`

**Description**: Partially update record (JSON Patch)

**Request Body**:
```json
[
  {
    "op": "replace",
    "path": "/title",
    "value": "Sunset at Santa Monica Pier (1985)"
  },
  {
    "op": "add",
    "path": "/metadata/keywords",
    "value": ["sunset", "pier", "1980s"]
  }
]
```

### 7.4 Record Media

**Endpoint**: `GET /api/v1/records/{recordId}/media`

**Description**: Get record's media files

**Response**:
```json
{
  "data": [
    {
      "recordMediaId": "bcd234",
      "mediaId": "efg567",
      "fileName": "sunset-santa-monica.jpg",
      "fileType": "image/jpeg",
      "fileSizeBytes": 2048576,
      "position": 0,
      "isPrimary": true,
      "thumbnailUrl": "https://cdn.example.com/media/efg567/thumbnail.jpg"
    }
  ],
  "meta": {
    "total": 1
  }
}
```

**Endpoint**: `POST /api/v1/records/{recordId}/media`

**Description**: Add media to record

**Request Body**:
```json
{
  "mediaId": "efg567",
  "position": 0,
  "isPrimary": true
}
```

**Endpoint**: `DELETE /api/v1/records/{recordId}/media/{recordMediaId}`

**Description**: Remove media from record

### 7.5 Record Relationships

**Endpoint**: `GET /api/v1/records/{recordId}/relationships`

**Description**: Get record's relationships

**Response**:
```json
{
  "data": [
    {
      "relationshipId": "hij890",
      "recordId": "yza901",
      "relatedRecordId": "klm123",
      "relatedRecordTitle": "Santa Monica Pier Aerial View",
      "relationshipType": "related_to",
      "relationshipDirection": "bidirectional",
      "createdAt": "2024-01-15T14:00:00Z"
    }
  ],
  "meta": {
    "total": 1
  }
}
```

**Endpoint**: `POST /api/v1/records/{recordId}/relationships`

**Description**: Create record relationship

**Request Body**:
```json
{
  "relatedRecordId": "klm123",
  "relationshipType": "related_to"
}
```

**Endpoint**: `DELETE /api/v1/records/{recordId}/relationships/{relationshipId}`

**Description**: Remove record relationship

### 7.6 Record Status

**Endpoint**: `POST /api/v1/records/{recordId}/status`

**Description**: Change record status (workflow)

**Request Body**:
```json
{
  "status": "in_review",
  "note": "Ready for editorial review"
}
```

**Status Flow**: `draft` → `in_review` → `approved` → `published`

### 7.7 Record Access Requests

**Endpoint**: `POST /api/v1/records/{recordId}/access-requests`

**Description**: Request access to restricted record

**Request Body**:
```json
{
  "requestedRole": "viewer",
  "justification": "Research purposes for academic paper"
}
```

**Response**:
```json
{
  "data": {
    "accessRequestId": "nop345",
    "status": "pending",
    "requestedRole": "viewer",
    "justification": "Research purposes for academic paper",
    "createdAt": "2024-01-15T15:00:00Z"
  },
  "meta": {}
}
```

### 7.8 Record History

**Endpoint**: `GET /api/v1/records/{recordId}/history`

**Description**: Get record's version history

**Response**:
```json
{
  "data": [
    {
      "historyId": "qrs678",
      "userId": "550e8400-e29b-41d4-a716-446655440000",
      "email": "john.doe@example.com",
      "action": "create",
      "previousState": null,
      "currentState": {
        "title": "Sunset at Santa Monica Pier",
        "status": "draft"
      },
      "ipAddress": "192.168.1.1",
      "createdAt": "2024-01-15T13:00:00Z"
    },
    {
      "historyId": "tuv901",
      "userId": "550e8400-e29b-41d4-a716-446655440000",
      "action": "update",
      "previousState": {
        "title": "Sunset at Santa Monica Pier"
      },
      "currentState": {
        "title": "Sunset at Santa Monica Pier (1985)"
      },
      "createdAt": "2024-01-15T13:30:00Z"
    }
  ],
  "meta": {
    "total": 2
  }
}
```

### 7.9 Record Export

**Endpoint**: `GET /api/v1/records/{recordId}/export`

**Description**: Export record data

**Query Parameters**:
```
?format=json&includeMedia=true&includeHistory=true
```

**Response**:
```json
{
  "data": {
    "exportId": "wxy234",
    "format": "json",
    "exportUrl": "https://cdn.example.com/exports/wxy234.json"
  },
  "meta": {}
}
```

## 8. Media Management API

### 8.1 Media Upload

**Endpoint**: `POST /api/v1/media/upload`

**Description**: Upload media file

**Request**:
```
Content-Type: multipart/form-data

{
  "file": <binary>,
  "fileName": "sunset-santa-monica.jpg",
  "organizationId": "550e8400-e29b-41d4-a716-446655440001"
}
```

**Response**:
```json
{
  "data": {
    "mediaId": "efg567",
    "fileName": "sunset-santa-monica.jpg",
    "fileType": "image/jpeg",
    "fileSizeBytes": 2048576,
    "status": "uploaded",
    "processingProgress": 0,
    "createdAt": "2024-01-15T16:00:00Z"
  },
  "meta": {}
}
```

### 8.2 Media List

**Endpoint**: `GET /api/v1/media`

**Description**: List media files

**Query Parameters**:
```
?organizationId=abc123&status=available&page=1&pageSize=20
```

**Response**:
```json
{
  "data": [
    {
      "mediaId": "efg567",
      "fileName": "sunset-santa-monica.jpg",
      "fileType": "image/jpeg",
      "fileSizeBytes": 2048576,
      "fileFormat": "jpeg",
      "status": "available",
      "thumbnailUrl": "https://cdn.example.com/media/efg567/thumbnail.jpg",
      "createdAt": "2024-01-15T16:00:00Z"
    }
  ],
  "meta": {
    "total": 1,
    "page": 1,
    "pageSize": 20,
    "totalPages": 1
  }
}
```

### 8.3 Media Details

**Endpoint**: `GET /api/v1/media/{mediaId}`

**Description**: Get media details

**Response**:
```json
{
  "data": {
    "mediaId": "efg567",
    "organizationId": "550e8400-e29b-41d4-a716-446655440001",
    "fileName": "sunset-santa-monica.jpg",
    "fileType": "image/jpeg",
    "fileSizeBytes": 2048576,
    "fileFormat": "jpeg",
    "checksum": "abc123...",
    "metadata": {
      "width": 1920,
      "height": 1080,
      "duration": null,
      "bitrate": null,
      "codec": null
    },
    "status": "available",
    "processingProgress": 100,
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
    "createdAt": "2024-01-15T16:00:00Z",
    "processedAt": "2024-01-15T16:05:00Z"
  },
  "meta": {}
}
```

### 8.4 Media Update

**Endpoint**: `PUT /api/v1/media/{mediaId}`

**Description**: Update media metadata

**Request Body**:
```json
{
  "metadata": {
    "title": "Sunset at Santa Monica Pier",
    "description": "Photograph taken on June 15, 1985"
  }
}
```

### 8.5 Media Thumbnails

**Endpoint**: `GET /api/v1/media/{mediaId}/thumbnails`

**Description**: Get available thumbnails

**Response**:
```json
{
  "data": [
    {
      "sizeWidth": 100,
      "sizeHeight": 100,
      "url": "https://cdn.example.com/media/efg567/thumbnail-100x100.jpg"
    },
    {
      "sizeWidth": 500,
      "sizeHeight": 281,
      "url": "https://cdn.example.com/media/efg567/thumbnail-500x281.jpg"
    },
    {
      "sizeWidth": 1920,
      "sizeHeight": 1080,
      "url": "https://cdn.example.com/media/efg567/fullsize.jpg"
    }
  ],
  "meta": {
    "total": 3
  }
}
```

### 8.6 Media Processing

**Endpoint**: `GET /api/v1/media/{mediaId}/processing-jobs`

**Description**: Get media processing jobs

**Response**:
```json
{
  "data": [
    {
      "jobId": "zab123",
      "jobType": "thumbnail",
      "status": "completed",
      "progress": 100,
      "createdAt": "2024-01-15T16:00:00Z",
      "startedAt": "2024-01-15T16:00:05Z",
      "completedAt": "2024-01-15T16:01:00Z"
    },
    {
      "jobId": "cde456",
      "jobType": "metadata_extract",
      "status": "completed",
      "progress": 100,
      "createdAt": "2024-01-15T16:00:00Z",
      "startedAt": "2024-01-15T16:01:05Z",
      "completedAt": "2024-01-15T16:02:00Z"
    }
  ],
  "meta": {
    "total": 2
  }
}
```

### 8.7 Media Download

**Endpoint**: `GET /api/v1/media/{mediaId}/download`

**Description**: Download media file

**Headers**:
```
Authorization: Bearer {access_token}
```

**Response**: Binary file stream with appropriate Content-Type

### 8.8 Media Delete

**Endpoint**: `DELETE /api/v1/media/{mediaId}`

**Description**: Delete media file (soft delete)

**Response**:
```json
{
  "data": {
    "mediaId": "efg567",
    "status": "deleted",
    "deletedAt": "2024-01-15T17:00:00Z"
  },
  "meta": {}
}
```

## 9. Search API

### 9.1 Basic Search

**Endpoint**: `GET /api/v1/search`

**Description**: Search across records and collections

**Query Parameters**:
```
?q=sunset&fields=title,description&status=published&accessLevel=public&page=1&pageSize=20
```

**Response**:
```json
{
  "data": [
    {
      "recordId": "yza901",
      "collectionId": "mno345",
      "collectionName": "Digital Photography Collection",
      "title": "Sunset at Santa Monica Pier",
      "description": "Photograph of sunset at Santa Monica Pier, 1985",
      "highlight": {
        "title": "<em>Sunset</em> at Santa Monica Pier",
        "description": "Photograph of <em>sunset</em> at Santa Monica Pier"
      },
      "score": 2.5,
      "matchType": "keyword"
    }
  ],
  "meta": {
    "total": 150,
    "page": 1,
    "pageSize": 20,
    "totalPages": 8,
    "took": 125,
    "query": "sunset"
  }
}
```

### 9.2 Advanced Search

**Endpoint**: `POST /api/v1/search/advanced`

**Description**: Advanced search with complex filters

**Request Body**:
```json
{
  "query": "sunset",
  "filters": {
    "status": ["published"],
    "accessLevel": ["public"],
    "dateRange": {
      "start": "1980-01-01",
      "end": "1989-12-31"
    },
    "organizationId": ["550e8400-e29b-41d4-a716-446655440001"],
    "collectionId": ["mno345"]
  },
  "facets": ["date", "format", "creator"],
  "sortBy": "relevance",
  "sortOrder": "desc",
  "page": 1,
  "pageSize": 20
}
```

**Response**:
```json
{
  "data": {
    "results": [
      {
        "recordId": "yza901",
        "title": "Sunset at Santa Monica Pier",
        "collectionName": "Digital Photography Collection",
        "score": 2.5
      }
    ],
    "facets": {
      "date": [
        {"bucket": "1980s", "count": 100},
        {"bucket": "1990s", "count": 50}
      ],
      "format": [
        {"bucket": "JPEG", "count": 120},
        {"bucket": "TIFF", "count": 30}
      ]
    },
    "meta": {
      "total": 150,
      "page": 1,
      "pageSize": 20,
      "totalPages": 8
    }
  },
  "meta": {}
}
```

### 9.3 Semantic Search

**Endpoint**: `POST /api/v1/search/semantic`

**Description**: Semantic search using embeddings

**Request Body**:
```json
{
  "query": "photos of sunset at beach",
  "embeddingModel": "text-embedding-3-small",
  "limit": 10,
  "minScore": 0.7
}
```

### 9.4 Similarity Search

**Endpoint**: `POST /api/v1/search/similarity`

**Description**: Find similar images or content

**Request Body**:
```json
{
  "mediaId": "efg567",
  "similarityType": "image",
  "limit": 10,
  "minScore": 0.8
}
```

### 9.5 Search Analytics

**Endpoint**: `GET /api/v1/search/analytics`

**Description**: Get search analytics

**Response**:
```json
{
  "data": {
    "totalSearches": 1500,
    "uniqueUsers": 250,
    "topQueries": [
      {"query": "sunset", "count": 150},
      {"query": "photograph", "count": 120}
    ],
    "emptySearches": 150,
    "averageResults": 25,
    "clickThroughRate": 0.45
  },
  "meta": {}
}
```

## 10. Access Control API

### 10.1 Permission Management

**Endpoint**: `GET /api/v1/access/permissions`

**Description**: Get user's permissions

**Response**:
```json
{
  "data": [
    {
      "permissionId": "jkl012",
      "userId": "550e8400-e29b-41d4-a716-446655440000",
      "resourceType": "collection",
      "resourceId": "mno345",
      "resourceName": "Digital Photography Collection",
      "permissionType": "admin",
      "grantedBy": "550e8400-e29b-41d4-a716-446655440000",
      "grantedAt": "2024-01-15T10:30:00Z"
    }
  ],
  "meta": {
    "total": 1
  }
}
```

### 10.2 Access Control Validation

**Endpoint**: `POST /api/v1/access/validate`

**Description**: Validate user access to resource

**Request Body**:
```json
{
  "resourceType": "collection",
  "resourceId": "mno345",
  "permissionType": "read"
}
```

**Response**:
```json
{
  "data": {
    "hasAccess": true,
    "permissionType": "admin",
    "grantedBy": "user",
    "isValid": true
  },
  "meta": {}
}
```

### 10.3 Role Management

**Endpoint**: `GET /api/v1/access/roles`

**Description**: Get available roles

**Response**:
```json
{
  "data": [
    {
      "roleId": "rst678",
      "organizationId": "550e8400-e29b-41d4-a716-446655440001",
      "name": "Collection Manager",
      "description": "Can manage collections and records",
      "permissions": ["read", "write", "delete", "manage_permissions"],
      "isDefault": false,
      "isSystemRole": false
    }
  ],
  "meta": {
    "total": 1
  }
}
```

## 11. Audit API

### 11.1 Audit Log

**Endpoint**: `GET /api/v1/audit/log`

**Description**: Get audit log

**Query Parameters**:
```
?start=2024-01-01&end=2024-12-31&resourceType=record&action=update&page=1&pageSize=50
```

**Response**:
```json
{
  "data": [
    {
      "auditId": "uvw901",
      "userId": "550e8400-e29b-41d4-a716-446655440000",
      "email": "john.doe@example.com",
      "action": "update",
      "actionCategory": "record",
      "resourceType": "record",
      "resourceId": "yza901",
      "resourceName": "Sunset at Santa Monica Pier",
      "previousState": {"title": "Old Title"},
      "currentState": {"title": "New Title"},
      "ipAddress": "192.168.1.1",
      "userAgent": "Mozilla/5.0...",
      "severity": "info",
      "createdAt": "2024-01-15T13:30:00Z"
    }
  ],
  "meta": {
    "total": 1,
    "page": 1,
    "pageSize": 50,
    "totalPages": 1
  }
}
```

### 11.2 Audit Export

**Endpoint**: `GET /api/v1/audit/export`

**Description**: Export audit log

**Query Parameters**:
```
?start=2024-01-01&end=2024-12-31&format=json
```

**Response**:
```json
{
  "data": {
    "exportId": "xyz234",
    "format": "json",
    "exportUrl": "https://cdn.example.com/exports/xyz234.json"
  },
  "meta": {}
}
```

## 12. Notification API

### 12.1 Notification List

**Endpoint**: `GET /api/v1/notifications`

**Description**: Get user notifications

**Query Parameters**:
```
?isRead=false&page=1&pageSize=20
```

**Response**:
```json
{
  "data": [
    {
      "notificationId": "abc123",
      "title": "New Collection Created",
      "body": "John created 'Digital Photography Collection'",
      "notificationType": "system",
      "relatedResourceType": "collection",
      "relatedResourceId": "mno345",
      "isRead": false,
      "readAt": null,
      "actionUrl": "/collections/mno345",
      "createdAt": "2024-01-15T10:30:00Z"
    }
  ],
  "meta": {
    "total": 1,
    "unreadCount": 1
  }
}
```

### 12.2 Mark as Read

**Endpoint**: `POST /api/v1/notifications/{notificationId}/read`

**Description**: Mark notification as read

### 12.3 Notification Preferences

**Endpoint**: `GET /api/v1/notifications/preferences`

**Description**: Get notification preferences

**Response**:
```json
{
  "data": [
    {
      "notificationType": "system",
      "channels": [
        {"channel": "email", "isSubscribed": true},
        {"channel": "push", "isSubscribed": false},
        {"channel": "in_app", "isSubscribed": true}
      ]
    }
  ],
  "meta": {
    "total": 3
  }
}
```

**Endpoint**: `PUT /api/v1/notifications/preferences`

**Description**: Update notification preferences

**Request Body**:
```json
{
  "notificationType": "system",
  "channel": "email",
  "isSubscribed": false
}
```

## 13. Error Responses

### 13.1 Standard Error Format

```json
{
  "errors": [
    {
      "code": "VALIDATION_ERROR",
      "message": "Invalid request body",
      "field": "email",
      "details": "Invalid email format"
    }
  ],
  "meta": {
    "requestId": "req_abc123"
  }
}
```

### 13.2 Error Codes

| Code | HTTP Status | Description |
|------|-------------|-------------|
| VALIDATION_ERROR | 400 | Input validation failed |
| AUTHENTICATION_ERROR | 401 | Authentication required/failed |
| AUTHORIZATION_ERROR | 403 | Insufficient permissions |
| RESOURCE_NOT_FOUND | 404 | Resource not found |
| CONFLICT_ERROR | 409 | Resource conflict |
| SERVER_ERROR | 500 | Internal server error |
| SERVICE_UNAVAILABLE | 503 | Service temporarily unavailable |

### 13.3 Validation Error Example

```json
{
  "errors": [
    {
      "code": "VALIDATION_ERROR",
      "message": "Email is required",
      "field": "email",
      "details": "Email field cannot be empty"
    },
    {
      "code": "VALIDATION_ERROR",
      "message": "Password must be at least 8 characters",
      "field": "password",
      "details": "Password length must be >= 8"
    }
  ],
  "meta": {
    "requestId": "req_xyz789"
  }
}
```

## 14. Rate Limiting

### 14.1 Rate Limit Headers

| Header | Description |
|--------|-------------|
| `X-RateLimit-Limit` | Maximum requests allowed |
| `X-RateLimit-Remaining` | Remaining requests in window |
| `X-RateLimit-Reset` | UTC timestamp when limit resets |
| `Retry-After` | Seconds to wait before retrying |

### 14.2 Rate Limit Tiers

| Tier | Requests/Minute | Requests/Day |
|------|-----------------|--------------|
| Free | 60 | 1,000 |
| Basic | 300 | 5,000 |
| Professional | 1,000 | 20,000 |
| Enterprise | 10,000 | 100,000 |

## 15. API Documentation

### 15.1 OpenAPI Specification

The API is documented using OpenAPI 3.0 specification available at:
- **Swagger UI**: `/api/docs`
- **OpenAPI JSON**: `/api/openapi.json`
- **Postman Collection**: `/api/postman.json`

### 15.2 API SDKs

Available SDKs:
- **JavaScript**: `@echoarchive/api-client`
- **Python**: `echoarchive-python`
- **Java**: `com.echoarchive:api-client`

### 15.3 Webhooks

Webhook endpoints for real-time notifications:

| Event | URL | Description |
|-------|-----|-------------|
| record.created | `/webhooks/record-created` | New record created |
| record.updated | `/webhooks/record-updated` | Record updated |
| record.deleted | `/webhooks/record-deleted` | Record deleted |
| media.uploaded | `/webhooks/media-uploaded` | Media uploaded |
| permission.changed | `/webhooks/permission-changed` | Permission changed |

---

**Version**: 1.0  
**Last Updated**: December 28, 2026  
**Next Review**: January 5, 2027
