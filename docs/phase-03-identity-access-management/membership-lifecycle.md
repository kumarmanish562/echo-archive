# Membership Lifecycle

## Overview

Membership represents a user's relationship with an organization, including their role and status.

## Membership Entity

```java
public class OrganizationMembership {
    private UUID id;
    private UUID organizationId;
    private UUID userId;
    private UUID roleId; // Role assigned to this membership
    private Status status;
    private Instant joinedAt;
    private Instant createdAt;
}
```

## Status Transitions

```
┌─────────────┐
│   PENDING   │ ←─── Invitation created
└──────┬──────┘
       │
       │ Accept
       ▼
┌─────────────┐
│   ACTIVE    │ ←─── User can participate
└──────┬──────┘
       │
       │ Suspend/Remove
       ▼
┌─────────────┐     ┌─────────────┐
│  SUSPENDED  │────▶│   REMOVED   │
└─────────────┘     └─────────────┘
```

## Lifecycle Events

### 1. Invitation Sent

**Trigger:** Organization owner or admin creates invitation

**State:** PENDING

**Action Required:** User accepts invitation

**Time Limit:** 7 days (default)

### 2. Invitation Accepted

**Trigger:** User clicks invitation link and authenticates

**State:** ACTIVE

**Actions:**
- Create membership record
- Update invitation status to ACCEPTED
- Send welcome notification
- Record audit event

### 3. Member Suspended

**Trigger:** Organization owner/admin suspends member

**State:** SUSPENDED

**Effects:**
- Immediate loss of all permissions
- Pending invitations remain valid
- Can be reactivated by admin

### 4. Member Removed

**Trigger:** Organization owner/admin removes member

**State:** REMOVED

**Effects:**
- Immediate loss of all permissions
- Audit trail preserved
- Cannot be reactivated (new invitation required)

### 5. Member Reactivated

**Trigger:** Organization owner/admin reactivates suspended member

**State:** ACTIVE

**Effects:**
- All permissions restored
- Historical data remains accessible

## Role-Based Access

### Role Assignment

Roles are assigned per membership, not globally.

| User | Organization | Role | Permissions |
|------|-------------|------|-------------|
| User A | Org 1 | OWNER | All |
| User A | Org 2 | RESEARCHER | View + Submit |
| User B | Org 1 | ARCHIVE_MANAGER | Manage + Review |
| User C | Org 1 | CONTRIBUTOR | Submit only |

### Role Hierarchy

```
OWNER (All permissions)
├── ORG_ADMIN
│   ├── ARCHIVE_MANAGER
│   │   ├── RESEARCHER
│   │   └── CONTRIBUTOR
│   └── COMMUNITY_REVIEWER
└── ARCHIVE_MANAGER (independent)
```

## API Endpoints

### Create Membership (via Invitation)

1. **Create Invitation**
   ```
   POST /api/v1/organizations/{id}/invitations
   Content-Type: application/json
   
   {
     "email": "newmember@example.com",
     "roleName": "RESEARCHER"
   }
   ```

2. **Accept Invitation**
   ```
   POST /api/v1/invitations/{token}/accept
   ```

### List Members

```
GET /api/v1/organizations/{id}/members
Authorization: Bearer <token>
```

### Update Membership Role

```
PATCH /api/v1/organizations/{id}/members/{memberId}
Content-Type: application/json

{
  "roleName": "ARCHIVE_MANAGER"
}
```

### Suspend Membership

```
PATCH /api/v1/organizations/{id}/members/{memberId}
Content-Type: application/json

{
  "status": "SUSPENDED"
}
```

### Remove Membership

```
DELETE /api/v1/organizations/{id}/members/{memberId}
Authorization: Bearer <token>
```

## Permission Inheritance

### Organization-Level Permissions

Each role has a set of permissions:

| Role | Permissions |
|------|-------------|
| OWNER | All permissions |
| ORG_ADMIN | Manage members, settings, view all |
| ARCHIVE_MANAGER | Manage archives, review records |
| RESEARCHER | View research materials |
| CONTRIBUTOR | Submit contributions |
| COMMUNITY_REVIEWER | Review submissions |

### Collection-Level Permissions

In addition to organization roles, individual collections can have:

| Permission | Description |
|------------|-------------|
| COLLECTION_VIEW | Read collection |
| COLLECTION_CREATE | Create records |
| COLLECTION_UPDATE | Update records |
| COLLECTION_DELETE | Delete records |
| COLLECTION_MANAGE_MEMBERS | Manage collection access |
| COLLECTION_SUBMIT_RECORD | Submit new records |
| COLLECTION_REVIEW_RECORD | Review submitted records |
| COLLECTION_PUBLISH_RECORD | Publish records |

## Security Considerations

### 1. Role Escalation Prevention
- Only owners can assign OWNER role
- Owners cannot demote themselves
- Multiple owners required before removing owner

### 2. Self-Removal Prevention
- User cannot remove self from organization
- Must transfer ownership first if owner
- Can leave organization by having owner remove them

### 3. Permission Validation
- Every API call validates organization membership
- Suspended members immediately lose access
- Token expiration doesn't grant continued access

### 4. Audit Trail
- All membership changes logged
- Before/after values captured
- Actor identity recorded

## Testing

### Membership Creation Test

```java
@Test
void acceptInvitation_createsActiveMembership() {
    var invitation = createInvitation();
    when(invitationRepository.findByTokenHash(any())).thenReturn(Optional.of(invitation));
    
    var context = service.acceptInvitation(invitation.getTokenHash());
    
    verify(membershipRepository).save(argThat(m -> 
        m.getStatus().equals(ACTIVE) &&
        m.getUserId().equals(invitation.getAcceptedById())
    ));
}
```

### Role Change Test

```java
@Test
void updateRole_requiresPermission() {
    var membership = createMembership(CONTRIBUTOR);
    
    assertThrows(AccessDeniedException.class, () -> {
        service.updateMemberRole(orgId, membership.getId(), userId, 
            new UpdateMemberRoleRequest("OWNER"));
    });
}
```

### Suspension Test

```java
@Test
void suspendedMemberCannotAccess() {
    var membership = createMembership(ARCHIVE_MANAGER);
    when(membershipRepository.findByOrganizationIdAndUserId(orgId, userId))
        .thenReturn(Optional.of(membership));
    
    // Suspended member
    when(membership.getStatus()).thenReturn(SUSPENDED);
    
    assertThrows(AccessDeniedException.class, () -> {
        service.getOrganization(orgId);
    });
}
```

## Audit Events

### Membership-Related Events

| Event | Description |
|-------|-------------|
| MEMBER_INVITED | New invitation created |
| MEMBER_JOINED | Invitation accepted |
| MEMBER_ROLE_UPDATED | Role changed |
| MEMBER_SUSPENDED | Membership suspended |
| MEMBER_REMOVED | Membership removed |
| MEMBER_REACTIVATED | Suspended member reactivated |
| INVITATION_REVOKED | Invitation revoked |
| INVITATION_EXPIRED | Invitation expired |