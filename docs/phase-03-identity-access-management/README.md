# Phase 03: Identity & Access Management (IAM)

**Status:** In Progress  
**Estimated Duration:** 2 weeks  
**Current Phase:** Local Development

## Overview

Phase 03 builds the secure identity and access management foundation for EchoArchive using Keycloak, OpenID Connect (OIDC), Spring Security, user profiles, organizations, memberships, and role-based access control.

## Architecture

### Component Responsibilities

| Component | Responsibility |
|-----------|---------------|
| Keycloak | Login, identity, password management, MFA foundation, token issuance |
| Spring Security | Token validation and request security |
| EchoArchive Identity Module | Local user profile and identity mapping |
| Organization Module | Organization and membership management |
| Authorization Module | Roles, permissions and access decisions |
| PostgreSQL | Application identity and authorization records |

### Authentication Flow

1. User opens EchoArchive Web or Mobile
2. Client redirects user to Keycloak
3. Keycloak authenticates user
4. Keycloak returns authorization code
5. Client exchanges code using PKCE
6. Client obtains access token
7. Client sends access token to Spring Boot API
8. Spring Security validates token
9. EchoArchive loads user's local profile and authorization context
10. Backend checks organization membership and resource permissions
11. API returns authorized result

## Keycloak Configuration

### Realm Configuration

- **Realm Name:** echoarchive
- **Local URL:** http://localhost:8081
- **Realm Issuer:** http://localhost:8081/realms/echoarchive
- **Email Verification:** Enabled
- **Login with Email:** Enabled
- **Password Policy:** Configured minimum length and complexity
- **Brute-force Protection:** Enabled
- **User Registration:** Invitation-based (no open registration)

### Clients

| Client | Type | Purpose |
|--------|------|---------|
| echoarchive-web | Public client | React web login |
| echoarchive-mobile | Public client | React Native login |
| echoarchive-api | Resource/audience | Backend API audience |

## User and Identity Management

### User Profile

```json
{
  "id": "user-uuid",
  "identityProvider": "KEYCLOAK",
  "identitySubject": "keycloak-subject-id",
  "email": "researcher@example.com",
  "displayName": "Aarav Sharma",
  "preferredLanguage": "hi",
  "status": "ACTIVE",
  "createdAt": "2026-11-28T10:00:00Z"
}
```

### User Lifecycle

1. **REGISTERED** - Account created in Keycloak
2. **EMAIL_VERIFICATION_PENDING** - Email verification required
3. **ACTIVE** - User can authenticate and use authorized features
4. **SUSPENDED** - Application access blocked by policy
5. **DEACTIVATED** - Account access withdrawn

## Organization Management

### Organization Features

- Register an organization
- View organization details
- Update organization profile
- Manage members
- Invite new members
- Change member roles
- Suspend or remove members
- View organization activity
- Assign collection-level access

### Membership

A user can belong to multiple organizations with different roles:

| User | Organization | Role |
|------|-------------|------|
| User A | Heritage Society | OWNER |
| User A | Folk Research Group | RESEARCHER |
| User B | Heritage Society | ARCHIVE_MANAGER |
| User C | Heritage Society | CONTRIBUTOR |

### Invitation Workflow

1. Organization Owner or authorized manager sends invitation
2. System creates secure, expiring invitation
3. Recipient receives invitation link
4. Recipient signs in or registers using Keycloak
5. Backend validates invitation and recipient
6. Membership is created with approved role
7. Invitation is marked ACCEPTED and audit event is recorded

## Authorization Model

### Platform Roles

| Role | Responsibility |
|------|---------------|
| PLATFORM_ADMIN | Platform-wide administration |
| PLATFORM_SUPPORT | Limited support and diagnostics |
| PUBLIC_USER | Basic authenticated public access |

### Organization Roles

| Role | Permissions |
|------|-------------|
| OWNER | Full organization administration |
| ORG_ADMIN | Manage organization settings and members |
| ARCHIVE_MANAGER | Manage archival operations |
| RESEARCHER | Access permitted research materials |
| CONTRIBUTOR | Submit and manage own permitted contributions |
| COMMUNITY_REVIEWER | Review assigned submissions |

### Collection-Level Permissions

- COLLECTION_VIEW
- COLLECTION_CREATE
- COLLECTION_UPDATE
- COLLECTION_DELETE
- COLLECTION_MANAGE_MEMBERS
- COLLECTION_SUBMIT_RECORD
- COLLECTION_REVIEW_RECORD
- COLLECTION_PUBLISH_RECORD

### Authorization Decision Hierarchy

1. Is the access token valid?
2. Is the local EchoArchive user active?
3. Is the requested organization active?
4. Is the user a member of that organization?
5. Does the membership have the required permission?
6. Does the requested resource belong to the expected organization?
7. Is there a specific resource-level permission or visibility restriction?
8. Are any additional cultural access restrictions applicable?

## Database Schema

### Tables

| Table | Purpose |
|-------|---------|
| users | Local EchoArchive user profile |
| user_identities | External identity-provider mapping |
| organizations | Organization details |
| organization_memberships | User-to-organization relationship |
| organization_invitations | Pending invitations |
| roles | Platform and organization roles |
| permissions | Supported application permissions |
| role_permissions | Role-to-permission mapping |
| collection_permissions | Resource-level access rules |
| audit_logs | Administrative and security activity |

## API Contracts

See `api-contracts.md` for complete API specification.

## Security Considerations

- **Never store passwords** in EchoArchive database (Keycloak handles credentials)
- **Hiding buttons in React does not secure endpoints** - all authorization happens on backend
- **Audit all administrative actions** for security investigation
- **Prevent IDOR** - verify organization ownership on all operations
- **Token validation** - validate signature, issuer, expiry, and audience

## Testing Strategy

See `testing-strategy.md` for comprehensive test coverage requirements.

## Acceptance Criteria

Phase 03 is complete when:

- [ ] Keycloak runs locally and the echoarchive realm is configured
- [ ] Web and mobile OIDC clients are configured separately
- [ ] PKCE is enabled for public clients
- [ ] Backend validates JWT signature, issuer, expiry and audience
- [ ] Local user profile is mapped to the Keycloak subject
- [ ] User can retrieve and update their own profile
- [ ] Organization creation and listing work
- [ ] Organization membership is persisted
- [ ] Organization roles are enforced by the backend
- [ ] Invitation creation, acceptance, expiry and revocation work
- [ ] Collection-level permission model is documented and testable
- [ ] Cross-organization access is denied
- [ ] Suspended users and memberships lose application access
- [ ] Administrative actions are written to audit logs
- [ ] Web login and logout work
- [ ] Mobile login and secure token storage work
- [ ] Authentication and authorization tests pass
- [ ] Documentation and local setup instructions are complete

## Next Steps

After Phase 03 completion:
- **Phase 04:** Archive & Collection Management
- **Phase 05:** Media Management & Storage
- **Phase 06:** Search & Discovery