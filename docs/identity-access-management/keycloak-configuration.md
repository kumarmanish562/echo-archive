# Keycloak Configuration

## Realm Configuration

Create a new realm named `echoarchive` in Keycloak.

### Realm Settings

| Setting | Value |
|---------|-------|
| Realm Name | echoarchive |
| Display Name | EchoArchive |
| Email Verification | Enabled |
| Login with Email | Enabled |
| Password Policy | minLength=8, forceLocked=true |
| Brute-force Protection | Enabled |
| User Registration | Disabled (invitation-based) |
| MFA | TOTP enabled |

### Email Configuration

```yaml
smtp-server:
  host: mailpit
  port: 1025
  from: noreply@echoarchive.local
  from-display-name: EchoArchive
  ssl: false
  starttls: false
  auth: false
```

## Client Configuration

### echoarchive-web

| Setting | Value |
|---------|-------|
| Client ID | echoarchive-web |
| Client Type | Public |
| Standard Flow Enabled | ON |
| Direct Access Grants | OFF |
| PKCE Code Challenge Method | S256 |
| Redirect URIs | http://localhost:5173/* |
| Web Origins | http://localhost:5173 |
| Logout Redirect URIs | http://localhost:5173/* |

### echoarchive-mobile

| Setting | Value |
|---------|-------|
| Client ID | echoarchive-mobile |
| Client Type | Public |
| Standard Flow Enabled | ON |
| Direct Access Grants | OFF |
| PKCE Code Challenge Method | S256 |
| Redirect URIs | echoarchive://auth/callback |
| Logout Redirect URIs | echoarchive://auth/callback |

### echoarchive-api

| Setting | Value |
|---------|-------|
| Client ID | echoarchive-api |
| Client Type | Confidential |
| Access Type | Bearer Only |
| Standard Flow Enabled | OFF |
| Direct Access Grants | OFF |
| Service Accounts | OFF |

## Role Configuration

### Platform Roles

1. **PLATFORM_ADMIN** - Platform-wide administration
2. **PLATFORM_SUPPORT** - Platform support and diagnostics
3. **PUBLIC_USER** - Basic authenticated public access

### Organization Roles

1. **OWNER** - Full organization administration
2. **ORG_ADMIN** - Manage organization settings and members
3. **ARCHIVE_MANAGER** - Manage archival operations
4. **RESEARCHER** - Access permitted research materials
5. **CONTRIBUTOR** - Submit and manage own permitted contributions
6. **COMMUNITY_REVIEWER** - Review assigned submissions

## Audience Mapper

Configure audience mapper for echoarchive-web and echoarchive-mobile clients to ensure tokens include the `echoarchive-api` audience.

## User Registration

Registration is disabled by default. Users are added via:

1. Organization invitations
2. Direct admin creation (for platform admins)
3. Future: Bulk import via CSV

## MFA Configuration

### TOTP (Time-based One-Time Password)

- Enabled by default
- Supported apps: Google Authenticator, FreeOTP
- Period: 30 seconds
- Digits: 6

### Future MFA Options

- SMS-based MFA
- Email-based MFA
- Hardware security keys (WebAuthn)

## Security Settings

| Setting | Value |
|---------|-------|
| Max Failure Wait Seconds | 900 |
| Minimum Quick Login Wait Seconds | 60 |
| Wait Increment Seconds | 60 |
| Quick Login Check Milliseconds | 1000 |
| Max Delta Time Seconds | 43200 |
| Failure Factor | 5 |
| Password Reset Allowed | Yes |
| Permanent Lockout | No |