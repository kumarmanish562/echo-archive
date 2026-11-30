# Organization Management

## Organization Entity

### Data Model

```java
public class Organization {
    private UUID id;
    private String name;
    private String slug; // URL-friendly identifier
    private String description;
    private Status status;
    private UUID createdById;
    private Instant createdAt;
    private Instant updatedAt;
}
```

### Status Values

| Status | Description |
|--------|-------------|
| ACTIVE | Organization fully operational |
| SUSPENDED | temporarily blocked |
| DELETED | Permanently closed (soft delete) |

## API Endpoints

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

**Response:**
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

### List User Organizations

```
GET /api/v1/organizations
Authorization: Bearer <token>
```

**Response:**
```json
[
  {
    "id": "org-uuid-1",
    "name": "Chhattisgarh Cultural Heritage Society",
    "slug": "chhattisgarh-cultural-heritage",
    "description": "Preserving regional cultural heritage",
    "status": "ACTIVE",
    "createdAt": "2026-11-28T10:00:00Z"
  },
  {
    "id": "org-uuid-2",
    "name": "Folk Research Group",
    "slug": "folk-research-group",
    "description": "Researching traditional folk arts",
    "status": "ACTIVE",
    "createdAt": "2026-11-28T11:00:00Z"
  }
]
```

### Get Organization Details

```
GET /api/v1/organizations/{id}
Authorization: Bearer <token>
```

**Response:**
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

## Slug Generation

### Algorithm

```java
private String generateSlug(String name) {
    return name.toLowerCase()
        .replaceAll("[^a-z0-9-]", "-")
        .replaceAll("-+", "-");
}
```

### Examples

| Input | Output |
|-------|--------|
| "Chhattisgarh Cultural Heritage Society" | "chhattisgarh-cultural-heritage" |
| "Mumbai Heritage Foundation" | "mumbai-heritage-foundation" |
| "Delhi Folk Research Group" | "delhi-folk-research-group" |

## Organization Membership

### Membership Entity

```java
public class OrganizationMembership {
    private UUID id;
    private UUID organizationId;
    private UUID userId;
    private UUID roleId; // Reference to role
    private Status status;
    private Instant joinedAt;
    private Instant createdAt;
}
```

### Status Values

| Status | Description |
|--------|-------------|
| PENDING | Invitation sent, not accepted |
| ACTIVE | Member actively participating |
| SUSPENDED | Temporarily removed |
| REMOVED | Manually removed |

## Role-Based Access

### Role Assignment

Roles belong to **membership**, not to the user globally.

| User | Organization | Role |
|------|-------------|------|
| User A | Heritage Society | OWNER |
| User A | Folk Research Group | RESEARCHER |
| User B | Heritage Society | ARCHIVE_MANAGER |
| User C | Heritage Society | CONTRIBUTOR |

### Permission Inheritance

Each role has specific permissions:

```
OWNER → All permissions
  ├── ORG_ADMIN
  │   ├── ARCHIVE_MANAGER
  │   │   ├── RESEARCHER
  │   │   └── CONTRIBUTOR
  │   └── COMMUNITY_REVIEWER
  └── ARCHIVE_MANAGER (independent)
```

## Invitation Workflow

### Create Invitation

```
POST /api/v1/organizations/{id}/invitations
Authorization: Bearer <token>
Content-Type: application/json

{
  "email": "newmember@example.com",
  "roleName": "RESEARCHER"
}
```

**Response:**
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
```

**Response:**
```json
{
  "id": "organization-uuid",
  "name": "Chhattisgarh Cultural Heritage Society",
  "role": "RESEARCHER",
  "status": "ACTIVE"
}
```

### Revoke Invitation

```
DELETE /api/v1/organizations/{id}/invitations/{invitationId}
Authorization: Bearer <token>
```

### List Invitations

```
GET /api/v1/organizations/{id}/invitations
Authorization: Bearer <token>
```

## Member Management

### List Members

```
GET /api/v1/organizations/{id}/members
Authorization: Bearer <token>
```

**Response:**
```json
[
  {
    "id": "membership-uuid-1",
    "userId": "user-uuid-1",
    "displayName": "Aarav Sharma",
    "email": "aarav@example.com",
    "roleId": "role-uuid-1",
    "roleName": "OWNER",
    "status": "ACTIVE",
    "joinedAt": "2026-11-28T10:00:00Z"
  },
  {
    "id": "membership-uuid-2",
    "userId": "user-uuid-2",
    "displayName": "Priya Patel",
    "email": "priya@example.com",
    "roleId": "role-uuid-2",
    "roleName": "RESEARCHER",
    "status": "ACTIVE",
    "joinedAt": "2026-11-28T11:00:00Z"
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

### Remove Member

```
DELETE /api/v1/organizations/{id}/members/{memberId}
Authorization: Bearer <token>
```

## Security Considerations

### 1. Organization Ownership
- Creator automatically becomes OWNER
- Cannot delete organization if no OWNER exists
- Transfer ownership before deletion

### 2. Permission Hierarchy
- Higher roles inherit permissions from lower roles
- Changes to role permissions affect all members with that role

### 3. Invitation Expiry
- Default: 7 days
- Invitations expire automatically
- Can be revoked before expiration

### 4. Duplicate Prevention
- One membership per user per organization
- One pending invitation per email per organization

## Testing

### Organization Creation Test

```java
@Test
void createOrganization_setsOwnerRole() {
    var request = new CreateOrganizationRequest("Test Org", "Desc");
    when(userProfileRepository.findById(userId)).thenReturn(Optional.of(userProfile));
    
    var response = organizationService.createOrganization(userId, request);
    
    verify(membershipRepository).save(argThat(membership -> 
        membership.getRoleId().equals(ownerRole.getId()) &&
        membership.getStatus().equals(ACTIVE)
    ));
}
```

### Invitation Acceptance Test

```java
@Test
void acceptInvitation_createsMembership() {
    var invitation = createInvitation();
    when(invitationRepository.findByTokenHash(any())).thenReturn(Optional.of(invitation));
    
    var context = organizationService.acceptInvitation(invitation.getTokenHash());
    
    verify(membershipRepository).save(argThat(membership -> 
        membership.getUserId().equals(invitation.getAcceptedById()) &&
        membership.getRoleId().equals(invitation.getRoleId())
    ));
}
```