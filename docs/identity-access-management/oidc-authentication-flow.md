# OIDC Authentication Flow

## Complete Authentication Flow

```
┌──────────────┐     1. Start Auth       ┌──────────────┐
│   Client     │ ──────────────────────> │   Keycloak   │
│  (Web/Mobile)│                         │   Server     │
└──────┬───────┘                         └──────┬───────┘
       │                                        │
       │     2. Auth Code + PKCE Challenge      │
       │<───────────────────────────────────────│
       │                                        │
       │     3. User Login Form                 │
       │───────────────────────────────────────>│
       │                                        │
       │     4. User Credentials                │
       │───────────────────────────────────────>│
       │                                        │
       │     5. Auth Code + PKCE Verifier       │
       │<───────────────────────────────────────│
       │                                        │
       │     6. Access Token + Refresh Token    │
       │<───────────────────────────────────────│
       │                                        │
       │     7. API Request with Bearer Token   │
       │───────────────────────────────────────>│
       │                                        │
       │     8. API Response                    │
       │<───────────────────────────────────────│
       │                                        │
       │     9. Token Refresh (if expired)      │
       │───────────────────────────────────────>│
       │                                        │
       │     10. New Access Token               │
       │<───────────────────────────────────────│
```

## Detailed Steps

### Step 1: Initiate Authentication (Client → Keycloak)

**Web:**
```typescript
// React Web
const authUrl = `${KEYCLOAK_URL}/realms/echoarchive/protocol/openid-connect/auth`;
const params = new URLSearchParams({
  client_id: 'echoarchive-web',
  redirect_uri: 'http://localhost:5173/auth/callback',
  response_type: 'code',
  code_challenge: pkceCodeChallenge,
  code_challenge_method: 'S256',
  scope: 'openid email profile'
});
window.location.href = `${authUrl}?${params.toString()}`;
```

**Mobile:**
```typescript
// React Native
const authUrl = `${KEYCLOAK_URL}/realms/echoarchive/protocol/openid-connect/auth`;
const params = new URLSearchParams({
  client_id: 'echoarchive-mobile',
  redirect_uri: 'echoarchive://auth/callback',
  response_type: 'code',
  code_challenge: pkceCodeChallenge,
  code_challenge_method: 'S256',
  scope: 'openid email profile'
});
await WebBrowser.openAuthSessionAsync(`${authUrl}?${params.toString()}`);
```

### Step 2: User Authentication (Keycloak Internal)

Keycloak displays login form and validates user credentials.

### Step 3: Code Exchange (Client → Keycloak)

```typescript
async function exchangeCodeForToken(code: string) {
  const response = await fetch(`${KEYCLOAK_URL}/realms/echoarchive/protocol/openid-connect/token`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/x-www-form-urlencoded'
    },
    body: new URLSearchParams({
      client_id: 'echoarchive-web',
      grant_type: 'authorization_code',
      code: code,
      redirect_uri: 'http://localhost:5173/auth/callback',
      code_verifier: pkceCodeVerifier
    })
  });
  
  const tokens = await response.json();
  return {
    accessToken: tokens.access_token,
    refreshToken: tokens.refresh_token,
    expiresIn: tokens.expires_in
  };
}
```

### Step 4: API Request (Client → Backend)

```typescript
const response = await fetch('/api/v1/users/me', {
  headers: {
    'Authorization': `Bearer ${accessToken}`
  }
});
```

### Step 5: Backend Validation

```java
// Spring Security validates JWT automatically
// Then custom converter extracts principal
@PreAuthorize("isAuthenticated()")
@GetMapping("/users/me")
public ResponseEntity<UserProfileResponse> getMyProfile(
    @CurrentUser UUID userId
) {
    // User is authenticated and authorized
}
```

## Token Structure

### Access Token (JWT)

```json
{
  "exp": 1701171600,
  "iat": 1701171300,
  "auth_time": 1701171200,
  "jti": "token-id",
  "iss": "http://localhost:8081/realms/echoarchive",
  "aud": ["echoarchive-api"],
  "acr": "1",
  "allowed-origins": ["http://localhost:5173"],
  "realm_access": {
    "roles": ["PLATFORM_USER", "PUBLIC_USER"]
  },
  "resource_access": {
    "echoarchive-api": {
      "roles": ["uma_protection"]
    }
  },
  "scope": "openid email profile",
  "email_verified": true,
  "preferred_username": "aarav.sharma",
  "sub": "keycloak-subject-id"
}
```

### Token Validation

```java
public class JwtAuthenticationConverter implements Converter<Jwt, JwtAuthenticationToken> {
    @Override
    public JwtAuthenticationToken convert(Jwt jwt) {
        // Validate issuer
        if (!jwt.getIssuer().equals("http://localhost:8081/realms/echoarchive")) {
            throw new OAuth2AuthenticationException("Invalid issuer");
        }
        
        // Validate audience
        if (!jwt.getAudience().contains("echoarchive-api")) {
            throw new OAuth2AuthenticationException("Invalid audience");
        }
        
        // Extract principal and create authentication token
        String subject = jwt.getClaimAsString("sub");
        // ... create authentication token
    }
}
```

## PKCE Implementation

### Code Challenge Generation

```typescript
function generatePkceVerifier(): string {
  const array = new Uint8Array(32);
  window.crypto.getRandomValues(array);
  return btoa(String.fromCharCode(...array))
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
    .replace(/=/g, '');
}

async function generateCodeChallenge(verifier: string): Promise<string> {
  const data = new TextEncoder().encode(verifier);
  const digest = await window.crypto.subtle.digest('SHA-256', data);
  return btoa(String.fromCharCode(...new Uint8Array(digest)))
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
    .replace(/=/g, '');
}
```

## Security Considerations

### 1. PKCE Protection
- Prevents authorization code interception attacks
- Verifier never leaves client
- Single-use codes

### 2. Token Storage
- **Web:** HTTP-only cookies (preferred) or memory
- **Mobile:** Expo SecureStore (iOS Keychain, Android Keystore)

### 3. Token Refresh
- Use refresh tokens to get new access tokens
- Implement token refresh retry logic
- Handle token expiration gracefully

### 4. Logout
- Clear tokens from storage
- Invalidate session on Keycloak (optional)
- Redirect to login screen

## Testing the Flow

### Using curl

```bash
# 1. Get authorization code
open "http://localhost:8081/realms/echoarchive/protocol/openid-connect/auth?client_id=echoarchive-web&redirect_uri=http://localhost:5173/auth/callback&response_type=code&code_challenge=...&code_challenge_method=S256"

# 2. Exchange code for tokens
curl -X POST \
  http://localhost:8081/realms/echoarchive/protocol/openid-connect/token \
  -H 'Content-Type: application/x-www-form-urlencoded' \
  -d 'client_id=echoarchive-web' \
  -d 'grant_type=authorization_code' \
  -d 'code=AUTH_CODE' \
  -d 'redirect_uri=http://localhost:5173/auth/callback' \
  -d 'code_verifier=VERIFIER'

# 3. Use access token
curl -X GET \
  http://localhost:8080/api/v1/users/me \
  -H 'Authorization: Bearer ACCESS_TOKEN'
```