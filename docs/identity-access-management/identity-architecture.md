# Identity Architecture

## Component Overview

### Keycloak (Identity Provider)

Keycloak handles all authentication and identity credentials:

- User registration and login
- Password management and recovery
- MFA (Multi-Factor Authentication) foundation
- Token issuance (JWT)
- Session management
- Identity federation (future: LDAP, SAML)

**Never** store user passwords in EchoArchive database.

### EchoArchive Identity Module

The identity module manages local EchoArchive user profiles mapped to Keycloak identities:

- **UserProfile** - Application-specific user information
- **UserIdentity** - Mapping to external identity provider
- Profile updates
- Login tracking
- User status management

### Security Layers

```
┌─────────────────────────────────────────────────────────────┐
│                        Client App                            │
│  (React Web / React Native)                                 │
│  - OIDC Flow (Authorization Code + PKCE)                    │
│  - Token Storage (Memory / SecureStore)                     │
└───────────────────────┬─────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────────┐
│                    Keycloak                                  │
│  - Authentication                                           │
│  - Token Issuance                                           │
│  - User Federation                                          │
└───────────────────────┬─────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────────┐
│              Spring Security (Resource Server)              │
│  - JWT Validation                                           │
│  - Token Decode                                             │
│  - Principal Extraction                                     │
└───────────────────────┬─────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────────┐
│           EchoArchive Identity Module                        │
│  - User Profile Loading                                     │
│  - Identity Mapping                                         │
│  - Authorization Context                                    │
└───────────────────────┬─────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────────┐
│              Organization & Authorization                    │
│  - Organization Membership                                  │
│  - Role Evaluation                                          │
│  - Resource Permissions                                     │
└─────────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────────┐
│                  Backend API Response                        │
│  - Authorized Resource                                      │
│  - Resource Permissions                                     │
└─────────────────────────────────────────────────────────────┘
```

## User Profile Design

### Data Model

```java
public class UserProfile {
    private UUID id;
    private String displayName;
    private String email;
    private String preferredLanguage;
    private Status status;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant lastLoginAt;
}
```

### Identity Mapping

```java
public class UserIdentity {
    private UUID id;
    private UUID userId;
    private Provider provider; // KEYCLOAK
    private String providerSubject; // Keycloak sub claim
    private Instant createdAt;
}
```

## Token Flow

1. **Authentication Request**
   ```
   POST /realms/echoarchive/protocol/openid-connect/auth
   ?client_id=echoarchive-web
   &redirect_uri=http://localhost:5173/auth/callback
   &response_type=code
   &code_challenge=...
   &code_challenge_method=S256
   ```

2. **Token Exchange**
   ```
   POST /realms/echoarchive/protocol/openid-connect/token
   ?client_id=echoarchive-web
   &grant_type=authorization_code
   &code=...
   &redirect_uri=http://localhost:5173/auth/callback
   &code_verifier=...
   ```

3. **API Request with Token**
   ```
   GET /api/v1/users/me
   Authorization: Bearer <access_token>
   ```

4. **Backend Validation**
   - Validate JWT signature
   - Validate issuer (http://localhost:8081/realms/echoarchive)
   - Validate audience (echoarchive-api)
   - Validate expiration
   - Extract user identity (sub claim)
   - Load local user profile
   - Apply authorization logic

## Security Principles

### 1. Defense in Depth
- Multiple security layers (frontend, backend, database)
- Token validation at every layer
- Database-level access controls

### 2. Least Privilege
- Default deny-all
- Explicit permission grants
- Role-based access

### 3. Audit Trail
- All administrative actions logged
- Security events captured
- Non-repudiation

### 4. Zero Trust
- No implicit trust
- Verify every request
- Re-validate permissions

## Identity Provider Agnosticism

The design supports multiple identity providers:

```
┌─────────────────────────────────────────────────────────────┐
│                     User Login                               │
└───────────────────────┬─────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────────┐
│              Keycloak (Primary)                              │
│  - Local Users                                              │
│  - LDAP Federation (Future)                                 │
│  - Social Login (Future)                                    │
└───────────────────────┬─────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────────┐
│           EchoArchive Identity Mapper                        │
│  - Provider: KEYCLOAK / LDAP / SOCIAL                       │
│  - Subject: provider-specific identifier                    │
│  - Local Profile: unified user data                         │
└─────────────────────────────────────────────────────────────┘
```

This allows adding LDAP, Google, or other identity providers without changing application logic.