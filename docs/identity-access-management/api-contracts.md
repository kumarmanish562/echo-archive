# API Contracts

## Base URL

```
http://localhost:8080/api/v1
```

## Authentication

All endpoints (except public ones) require Bearer token:

```
Authorization: Bearer <access_token>
```

## Common Response Codes

| Code | Description |
|------|-------------|
| 200 | Success |
| 201 | Created |
| 204 | No Content |
| 400 | Bad Request |
| 401 | Unauthorized |
| 403 | Forbidden |
| 404 | Not Found |
| 409 | Conflict |
| 422 | Validation Error |

## Identity APIs

### Get Auth Context

```
GET /api/v1/auth/me
Authorization: Bearer <token>
```

**Response (200):**
```json
{
  "user": {
    "id": "user-uuid",
    "displayName": "Aarav Sharma",
    "email": "researcher@example.com",
    "status": "ACTIVE"
  },
  "organizations": [
    {
      "id": "org-uuid",
      "name": "Chhattisgarh Cultural Heritage Society",
      "role": "RESEARCHER",
      "status": "ACTIVE"
    }
  ]
}
```

### Get My Profile

```
GET /api/v1/users/me
Authorization: Bearer <token>
```

**Response (200):**
```json
{
  "id": "user-uuid",
  "displayName": "Aarav Sharma",
  "email": "researcher@example.com",
  "preferredLanguage": "en",
  "status": "ACTIVE",
  "createdAt": "2026-11-28T10:00:00Z"
}
```

### Update My Profile

```
PATCH /api/v1/users/me
Authorization: Bearer <token>
Content-Type: application/json

{
  "displayName": "Aarav Kumar Sharma",
  "preferredLanguage": "hi"
}
```

**Response (200):**
```json
{
  "id": "user-uuid",
  "displayName": "Aarav Kumar Sharma",
  "email": "researcher@example.com",
  "preferredLanguage": "hi",
  "status": "ACTIVE",
  "createdAt": "2026-11-28T10:00:00Z"
}
```

### Get My Organizations

```
GET /api/v1/users/me/organizations
Authorization: Bearer <token>
```

**Response (200):**
```json
[
  {
    "id": "org-uuid-1",
    "name": "Chhattisgarh Cultural Heritage Society",
    "role": "RESEARCHER",
    "status": "ACTIVE"
  },
  {
    "id": "org-uuid-2",
    "name": "Folk Research Group",
    "role": "CONTRIBUTOR",
    "status": "ACTIVE"
  }
]
```

## Organization APIs

### Create Organization

```
POST /api/v1/organizations
Authorization: Bearer <token>
Content-Type: application/json

{
  "name": "Chhattisgarh Cultural Heritage Society",
  "description": "Preserving regional cultural heritage"
}
```

**Response (201):**
```json
{
  "id": "organization-uuid",
  "name": "Chhattisgarh Cultural Heritage Society",
  "slug": "chhattisgarh-cultural-heritage",
  "description": "Preserving regional cultural heritage",
  "status": "ACTIVE",
  "createdAt": "2026-11-28T10:00:00Z"
}
```

### List Organizations

```
GET /api/v1/organizations
Authorization: Bearer <token>
```

**Response (200):**
```json
[
  {
    "id": "organization-uuid",
    "name": "Chhattisgarh Cultural Heritage Society",
    "slug": "chhattisgarh-cultural-heritage",
    "description": "Preserving regional cultural heritage",
    "status": "ACTIVE",
    "createdAt": "2026-11-28T10:00:00Z"
  }
]
```

### Get Organization

```
GET /api/v1/organizations/{id}
Authorization: Bearer <token>
```

**Response (200):**
```json
{
  "id": "organization-uuid",
  "name": "Chhattisgarh Cultural Heritage Society",
  "slug": "chhattisgarh-cultural-heritage",
  "description": "Preserving regional cultural heritage",
  "status": "ACTIVE",
  "createdAt": "2026-11-28T10:00:00Z"
}
```

### Update Organization

```
PATCH /api/v1/organizations/{id}
Authorization: Bearer <token>
Content-Type: application/json

{
  "name": "Chhattisgarh Cultural Heritage Society",
  "description": "Preserving and promoting regional cultural heritage"
}
```

**Response (200):**
```json
{
  "id": "organization-uuid",
  "name": "Chhattisgarh Cultural Heritage Society",
  "slug": "chhattisgarh-cultural-heritage",
  "description": "Preserving and promoting regional cultural heritage",
  "status": "ACTIVE",
  "createdAt": "2026-11-28T10:00:00Z"
}
```

### Invite Member

```
POST /api/v1/organizations/{id}/invitations
Authorization: Bearer <token>
Content-Type: application/json

{
  "email": "newmember@example.com",
  "roleName": "RESEARCHER"
}
```

**Response (201):**
```json
{
  "id": "invitation-uuid",
  "organizationId": "organization-uuid",
  "invitedEmail": "newmember@example.com",
  "roleId": "role-uuid",
  "roleName": "RESEARCHER",
  "status": "PENDING",
  "expiresAt": "2026-12-05T10:00:00Z",
  "createdAt": "2026-11-28T10:00:00Z"
}
```

### Accept Invitation

```
POST /api/v1/invitations/{token}/accept
Content-Type: application/json

{
  "token": "invitation-token"
}
```

**Response (200):**
```json
{
  "id": "organization-uuid",
  "name": "Chhattisgarh Cultural Heritage Society",
  "role": "RESEARCHER",
  "status": "ACTIVE"
}
```

### List Members

```
GET /api/v1/organizations/{id}/members
Authorization: Bearer <token>
```

**Response (200):**
```json
[
  {
    "id": "membership-uuid",
    "userId": "user-uuid",
    "displayName": "Aarav Sharma",
    "email": "aarav@example.com",
    "roleId": "role-uuid",
    "roleName": "RESEARCHER",
    "status": "ACTIVE",
    "joinedAt": "2026-11-28T10:00:00Z"
  }
]
```

### Update Member Role

```
PATCH /api/v1/organizations/{id}/members/{memberId}
Authorization: Bearer <token>
Content-Type: application/json

{
  "roleName": "ARCHIVE_MANAGER"
}
```

**Response (204):** No Content

### Remove Member

```
DELETE /api/v1/organizations/{id}/members/{memberId}
Authorization: Bearer <token>
```

**Response (204):** No Content

### Revoke Invitation

```
DELETE /api/v1/organizations/{id}/invitations/{invitationId}
Authorization: Bearer <token>
```

**Response (204):** No Content

### List Invitations

```
GET /api/v1/organizations/{id}/invitations
Authorization: Bearer <token>
```

**Response (200):**
```json
[
  {
    "id": "invitation-uuid",
    "organizationId": "organization-uuid",
    "invitedEmail": "newmember@example.com",
    "roleId": "role-uuid",
    "roleName": "RESEARCHER",
    "status": "PENDING",
    "expiresAt": "2026-12-05T10:00:00Z",
    "createdAt": "2026-11-28T10:00:00Z"
  }
]
```

### Get My Permissions

```
GET /api/v1/organizations/{id}/permissions
Authorization: Bearer <token>
```

**Response (200):**
```json
{
  "permissions": [
    "COLLECTION_VIEW",
    "COLLECTION_SUBMIT_RECORD",
    "ORGANIZATION_VIEW"
  ]
}
```

### List Roles

```
GET /api/v1/organizations/{id}/roles
Authorization: Bearer <token>
```

**Response (200):**
```json
[
  {
    "id": "role-uuid-1",
    "name": "Owner",
    "code": "OWNER",
    "description": "Full organization administration"
  },
  {
    "id": "role-uuid-2",
    "name": "Administrator",
    "code": "ORG_ADMIN",
    "description": "Manage organization settings and members"
  }
]
```

### Get Member Permissions

```
GET /api/v1/organizations/{id}/members/{memberId}/permissions
Authorization: Bearer <token>
```

**Response (200):**
```json
{
  "permissions": [
    "COLLECTION_VIEW",
    "COLLECTION_UPDATE",
    "COLLECTION_SUBMIT_RECORD",
    "ORGANIZATION_VIEW"
  ]
}
```

## Request/Response DTOs

### CreateOrganizationRequest

```json
{
  "name": "Chhattisgarh Cultural Heritage Society",
  "description": "Preserving regional cultural heritage"
}
```

### UpdateOrganizationRequest

```json
{
  "name": "Chhattisgarh Cultural Heritage Society",
  "description": "Preserving and promoting regional cultural heritage"
}
```

### InviteMemberRequest

```json
{
  "email": "newmember@example.com",
  "roleName": "RESEARCHER"
}
```

### UpdateMemberRoleRequest

```json
{
  "roleName": "ARCHIVE_MANAGER"
}
```

### UserProfileResponse

```json
{
  "id": "user-uuid",
  "displayName": "Aarav Sharma",
  "email": "researcher@example.com",
  "preferredLanguage": "en",
  "status": "ACTIVE",
  "createdAt": "2026-11-28T10:00:00Z"
}
```

### OrganizationResponse

```json
{
  "id": "organization-uuid",
  "name": "Chhattisgarh Cultural Heritage Society",
  "slug": "chhattisgarh-cultural-heritage",
  "description": "Preserving regional cultural heritage",
  "status": "ACTIVE",
  "createdAt": "2026-11-28T10:00:00Z"
}
```

### OrganizationMemberResponse

```json
{
  "id": "membership-uuid",
  "userId": "user-uuid",
  "displayName": "Aarav Sharma",
  "email": "aarav@example.com",
  "roleId": "role-uuid",
  "roleName": "RESEARCHER",
  "status": "ACTIVE",
  "joinedAt": "2026-11-28T10:00:00Z"
}
```

### OrganizationInvitationResponse

```json
{
  "id": "invitation-uuid",
  "organizationId": "organization-uuid",
  "invitedEmail": "newmember@example.com",
  "roleId": "role-uuid",
  "roleName": "RESEARCHER",
  "status": "PENDING",
  "expiresAt": "2026-12-05T10:00:00Z",
  "createdAt": "2026-11-28T10:00:00Z"
}
```

### UserPermissionsResponse

```json
{
  "permissions": [
    "COLLECTION_VIEW",
    "COLLECTION_SUBMIT_RECORD",
    "ORGANIZATION_VIEW"
  ]
}
```

### OrganizationRoleResponse

```json
{
  "id": "role-uuid",
  "name": "Owner",
  "code": "OWNER",
  "description": "Full organization administration"
}
```

## Error Responses

### Authentication Error

**401 Unauthorized:**
```json
{
  "error": "unauthorized",
  "error_description": "Full authentication is required to access this resource"
}
```

### Authorization Error

**403 Forbidden:**
```json
{
  "error": "forbidden",
  "error_description": "Access is denied"
}
```

### Validation Error

**422 Unprocessable Entity:**
```json
{
  "error": "validation_error",
  "message": "Invalid input",
  "details": [
    {
      "field": "name",
      "message": "Name is required"
    }
  ]
}
```

### Not Found

**404 Not Found:**
```json
{
  "error": "not_found",
  "message": "Organization not found"
}
```

### Conflict

**409 Conflict:**
```json
{
  "error": "conflict",
  "message": "User is already a member of this organization"
}
```