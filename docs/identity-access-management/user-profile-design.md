# User Profile Design

## Data Model

### UserProfile Entity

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

### UserIdentity Entity

```java
public class UserIdentity {
    private UUID id;
    private UUID userId;
    private Provider provider; // KEYCLOAK, LDAP, SOCIAL
    private String providerSubject; // External provider's user ID
    private Instant createdAt;
}
```

## User Profile Fields

### Required Fields

| Field | Type | Description |
|-------|------|-------------|
| id | UUID | Unique identifier |
| email | String | User's email address |
| status | Enum | Account status |
| createdAt | Instant | Account creation time |

### Optional Fields

| Field | Type | Description |
|-------|------|-------------|
| displayName | String | User's display name |
| preferredLanguage | String | User's preferred language (e.g., "en", "hi") |
| biography | String | User's biography |
| country | String | User's country |
| region | String | User's region/state |
| profilePhotoUrl | String | URL to user's profile photo |

## User Profile Lifecycle

### Status Transitions

```
REGISTERED → EMAIL_VERIFICATION_PENDING → ACTIVE
         ↘ SUSPENDED (can be reactivated)
          ↘ DEACTIVATED (irreversible)
```

### Status Definitions

| Status | Description | Allowed Actions |
|--------|-------------|-----------------|
| REGISTERED | Account created in Keycloak | Email verification |
| EMAIL_VERIFICATION_PENDING | Email not yet verified | Verify email |
| ACTIVE | Fully operational | All authorized actions |
| SUSPENDED | Temporarily blocked | none (except appeal) |
| DEACTIVATED | Permanently closed | none |

## API Endpoints

### Get Current User Profile

```
GET /api/v1/users/me
Authorization: Bearer <token>
```

**Response:**
```json
{
  "id": "user-uuid",
  "displayName": "Aarav Sharma",
  "email": "researcher@example.com",
  "preferredLanguage": "en",
  "status": "ACTIVE",
  "createdAt": "2026-11-28T10:00:00Z",
  "lastLoginAt": "2026-11-28T11:30:00Z"
}
```

### Update Current User Profile

```
PATCH /api/v1/users/me
Authorization: Bearer <token>
Content-Type: application/json

{
  "displayName": "Aarav Kumar Sharma",
  "preferredLanguage": "hi",
  "biography": "Digital heritage preservationist",
  "country": "India",
  "region": "Chhattisgarh"
}
```

**Response:**
```json
{
  "id": "user-uuid",
  "displayName": "Aarav Kumar Sharma",
  "email": "researcher@example.com",
  "preferredLanguage": "hi",
  "status": "ACTIVE",
  "createdAt": "2026-11-28T10:00:00Z",
  "biography": "Digital heritage preservationist",
  "country": "India",
  "region": "Chhattisgarh"
}
```

## Profile Photo

### Upload Profile Photo (Media Upload API)

```typescript
// Handled via Media Upload & Profile API
POST /api/v1/users/me/photo
Authorization: Bearer <token>
Content-Type: multipart/form-data

// Request body: form-data with 'photo' field
```

## Security Considerations

### 1. Email Uniqueness
- Email addresses must be unique across the platform
- Keycloak enforces this
- Local profile syncs with Keycloak

### 2. Identity Provider Mapping
- One user can have multiple identity providers
- Each provider maps to one subject
- Example: User can log in via Keycloak or LDAP with same profile

### 3. Profile Privacy
- Email visible to organization members (configurable)
- Display name visible to all authenticated users
- Contact information restricted to organization admins

## Localization

### Preferred Language

```typescript
// Language codes follow ISO 639-1 standard
const languages = [
  { code: 'en', name: 'English' },
  { code: 'hi', name: 'Hindi' },
  { code: 'mr', name: 'Marathi' },
  { code: 'te', name: 'Telugu' },
  // ... add more as needed
];
```

### Date/Time Formatting

Use user's preferred language for:
- Date display
- Time display
- Number formatting
- Currency formatting (future)

## Testing

### Unit Tests

```java
@Test
void updateUserProfile_updatesFields() {
    var profile = UserProfile.builder()
        .id(userId)
        .displayName("Old Name")
        .build();
    
    var request = new UpdateUserProfileRequest("New Name", null);
    
    var updated = service.updateUserProfile(userId, request);
    
    assertEquals("New Name", updated.displayName());
}
```

### Integration Tests

```java
@Test
void profileUpdate_requiresAuthentication() {
    mockMvc.perform(patch("/api/v1/users/me")
            .contentType(APPLICATION_JSON)
            .content("{}"))
        .andExpect(status().isUnauthorized());
}
```