# Web Authentication Implementation

## React + TypeScript Implementation

### Authentication Service

```typescript
// apps/web/echoarchive-web/src/services/authService.ts
import { getAuthUrl, exchangeCodeForToken, refreshAccessToken } from '../lib/auth';

export class AuthService {
  private accessToken: string | null = null;
  private refreshToken: string | null = null;
  private tokenExpiry: number = 0;

  constructor() {
    // Try to restore session from memory
    const saved = sessionStorage.getItem('auth_session');
    if (saved) {
      const { accessToken, refreshToken, expiry } = JSON.parse(saved);
      this.accessToken = accessToken;
      this.refreshToken = refreshToken;
      this.tokenExpiry = expiry;
    }
  }

  async login(): Promise<void> {
    const authUrl = getAuthUrl();
    window.location.href = authUrl;
  }

  async handleCallback(code: string): Promise<void> {
    try {
      const tokens = await exchangeCodeForToken(code);
      this.setTokens(tokens.accessToken, tokens.refreshToken, tokens.expiresIn);
      window.location.href = '/dashboard';
    } catch (error) {
      console.error('Token exchange failed:', error);
      this.logout();
      throw error;
    }
  }

  private setTokens(accessToken: string, refreshToken: string, expiresIn: number): void {
    this.accessToken = accessToken;
    this.refreshToken = refreshToken;
    this.tokenExpiry = Date.now() + expiresIn * 1000;

    // Store in session storage (not localStorage for better security)
    sessionStorage.setItem('auth_session', JSON.stringify({
      accessToken,
      refreshToken,
      expiry: this.tokenExpiry
    }));
  }

  async getAccessToken(): Promise<string> {
    if (this.isTokenValid()) {
      return this.accessToken!;
    }

    if (await this.isTokenNearExpiry()) {
      await this.refreshTokens();
    }

    return this.accessToken!;
  }

  private isTokenValid(): boolean {
    return !!this.accessToken && Date.now() < this.tokenExpiry;
  }

  private async isTokenNearExpiry(): Promise<boolean> {
    return Date.now() > (this.tokenExpiry - 30000); // Refresh 30s before expiry
  }

  private async refreshTokens(): Promise<void> {
    if (!this.refreshToken) {
      throw new Error('No refresh token available');
    }

    try {
      const newTokens = await refreshAccessToken(this.refreshToken);
      this.setTokens(
        newTokens.accessToken,
        newTokens.refreshToken,
        newTokens.expiresIn
      );
    } catch (error) {
      console.error('Token refresh failed:', error);
      this.logout();
      throw error;
    }
  }

  logout(): void {
    this.accessToken = null;
    this.refreshToken = null;
    this.tokenExpiry = 0;
    sessionStorage.removeItem('auth_session');
    
    // Optional: Logout from Keycloak
    window.location.href = `${KEYCLOAK_URL}/realms/echoarchive/protocol/openid-connect/logout?redirect_uri=${encodeURIComponent(window.location.origin)}`;
  }

  isAuthenticated(): boolean {
    return this.isTokenValid();
  }
}

// Global instance
export const authService = new AuthService();
```

### Keycloak Configuration

```typescript
// apps/web/echoarchive-web/src/lib/authConfig.ts
export const KEYCLOAK_URL = 'http://localhost:8081';
export const CLIENT_ID = 'echoarchive-web';
export const REDIRECT_URI = 'http://localhost:5173/auth/callback';

export function getAuthUrl(): string {
  const authUrl = `${KEYCLOAK_URL}/realms/echoarchive/protocol/openid-connect/auth`;
  const params = new URLSearchParams({
    client_id: CLIENT_ID,
    redirect_uri: REDIRECT_URI,
    response_type: 'code',
    scope: 'openid email profile',
    prompt: 'consent' // Always show login screen for development
  });
  return `${authUrl}?${params.toString()}`;
}

export async function exchangeCodeForToken(code: string): Promise<{
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
}> {
  const response = await fetch(`${KEYCLOAK_URL}/realms/echoarchive/protocol/openid-connect/token`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/x-www-form-urlencoded'
    },
    body: new URLSearchParams({
      client_id: CLIENT_ID,
      grant_type: 'authorization_code',
      code,
      redirect_uri: REDIRECT_URI,
      code_verifier: getPKCEVerifier() // From PKCE implementation
    })
  });

  if (!response.ok) {
    throw new Error('Token exchange failed');
  }

  const data = await response.json();
  return {
    accessToken: data.access_token,
    refreshToken: data.refresh_token,
    expiresIn: data.expires_in
  };
}
```

### React Auth Provider

```typescript
// apps/web/echoarchive-web/src/contexts/AuthContext.tsx
import React, { createContext, useContext, useState, useEffect } from 'react';
import { authService } from '../services/authService';

interface AuthContextType {
  user: {
    id: string;
    email: string;
    displayName: string;
  } | null;
  organizations: Array<{
    id: string;
    name: string;
    role: string;
  }>;
  login: () => Promise<void>;
  logout: () => void;
  isAuthenticated: boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<AuthContextType['user']>(null);
  const [organizations, setOrganizations] = useState<AuthContextType['organizations']>([]);
  const [isAuthenticated, setIsAuthenticated] = useState(false);

  useEffect(() => {
    // Check authentication status on mount
    if (authService.isAuthenticated()) {
      loadUserProfile();
    }
  }, []);

  async function loadUserProfile() {
    try {
      const token = await authService.getAccessToken();
      const response = await fetch('/api/v1/auth/me', {
        headers: {
          'Authorization': `Bearer ${token}`
        }
      });

      if (response.ok) {
        const data = await response.json();
        setUser(data.user);
        setOrganizations(data.organizations || []);
        setIsAuthenticated(true);
      }
    } catch (error) {
      console.error('Failed to load user profile:', error);
      authService.logout();
      setIsAuthenticated(false);
    }
  }

  async function login() {
    await authService.login();
  }

  function logout() {
    authService.logout();
    setUser(null);
    setOrganizations([]);
    setIsAuthenticated(false);
  }

  return (
    <AuthContext.Provider value={{
      user,
      organizations,
      login,
      logout,
      isAuthenticated
    }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}
```

### Protected Routes

```typescript
// apps/web/echoarchive-web/src/app/ProtectedRoute.tsx
import React from 'react';
import { Navigate } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';
import { Spinner } from '../components/ui/Spinner';

interface ProtectedRouteProps {
  children: React.ReactNode;
}

export function ProtectedRoute({ children }: ProtectedRouteProps) {
  const { isAuthenticated, user } = useAuth();

  if (!user) {
    return <Spinner />;
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  return <>{children}</>;
}
```

### Login Page

```typescript
// apps/web/echoarchive-web/src/pages/login/LoginPage.tsx
import React from 'react';
import { useAuth } from '../../contexts/AuthContext';

export function LoginPage() {
  const { login } = useAuth();

  return (
    <div className="min-h-screen flex items-center justify-center bg-gray-50">
      <div className="max-w-md w-full">
        <div className="text-center mb-8">
          <h1 className="text-3xl font-bold text-gray-900">EchoArchive</h1>
          <p className="text-gray-600 mt-2">
            Digital cultural heritage preservation platform
          </p>
        </div>

        <button
          onClick={() => login()}
          className="w-full flex items-center justify-center gap-2 bg-blue-600 hover:bg-blue-700 text-white py-3 px-4 rounded-lg transition-colors"
        >
          <svg className="w-5 h-5" fill="currentColor" viewBox="0 0 24 24">
            {/* Keycloak icon */}
          </svg>
          Sign in with Keycloak
        </button>

        <div className="mt-6 text-center text-sm text-gray-600">
          <p>By signing in, you agree to our Terms of Service and Privacy Policy</p>
        </div>
      </div>
    </div>
  );
}
```

### Dashboard with Authentication

```typescript
// apps/web/echoarchive-web/src/pages/dashboard/DashboardPage.tsx
import React from 'react';
import { useAuth } from '../../contexts/AuthContext';

export function DashboardPage() {
  const { user, organizations, logout } = useAuth();

  return (
    <div className="min-h-screen bg-gray-50">
      <header className="bg-white shadow-sm">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-4">
          <div className="flex items-center justify-between">
            <h1 className="text-xl font-semibold text-gray-900">
              EchoArchive Dashboard
            </h1>
            <div className="flex items-center gap-4">
              <span className="text-sm text-gray-600">{user?.displayName}</span>
              <button
                onClick={logout}
                className="text-sm text-blue-600 hover:text-blue-800"
              >
                Sign out
              </button>
            </div>
          </div>
        </div>
      </header>

      <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
        {organizations.length === 0 ? (
          <div className="text-center py-12">
            <h2 className="text-xl font-semibold text-gray-900">No organizations yet</h2>
            <p className="text-gray-600 mt-2">Create or join an organization to get started</p>
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            {organizations.map(org => (
              <div key={org.id} className="bg-white rounded-lg shadow p-6">
                <h3 className="text-lg font-medium text-gray-900">{org.name}</h3>
                <p className="text-sm text-gray-600 mt-1">Role: {org.role}</p>
              </div>
            ))}
          </div>
        )}
      </main>
    </div>
  );
}
```

## Routing Configuration

```typescript
// apps/web/echoarchive-web/src/app/App.tsx
import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from '../contexts/AuthContext';
import { LoginPage } from '../pages/login/LoginPage';
import { DashboardPage } from '../pages/dashboard/DashboardPage';
import { ProtectedRoute } from './ProtectedRoute';

function AppRoutes() {
  const { isAuthenticated } = useAuth();

  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/auth/callback" element={<AuthCallback />} />
      <Route path="/dashboard" element={
        <ProtectedRoute>
          <DashboardPage />
        </ProtectedRoute>
      } />
      <Route path="/" element={<Navigate to={isAuthenticated ? '/dashboard' : '/login'} replace />} />
    </Routes>
  );
}

function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <AppRoutes />
      </BrowserRouter>
    </AuthProvider>
  );
}

export default App;
```

## PKCE Implementation

```typescript
// apps/web/echoarchive-web/src/lib/pkce.ts
export function generatePKCEVerifier(): string {
  const array = new Uint8Array(32);
  window.crypto.getRandomValues(array);
  return btoa(String.fromCharCode(...array))
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
    .replace(/=/g, '');
}

export async function generateCodeChallenge(verifier: string): Promise<string> {
  const data = new TextEncoder().encode(verifier);
  const digest = await window.crypto.subtle.digest('SHA-256', data);
  return btoa(String.fromCharCode(...new Uint8Array(digest)))
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
    .replace(/=/g, '');
}

// Store verifier for token exchange
let pkceVerifier: string;

export function storePKCEVerifier(verifier: string): void {
  pkceVerifier = verifier;
}

export function getPKCEVerifier(): string {
  return pkceVerifier;
}
```

## Security Considerations

### 1. Token Storage
- Use `sessionStorage` instead of `localStorage`
- Tokens never stored in cookies (stateless API)
- Clear tokens on logout

### 2. HTTPS
- Force HTTPS in production
- HSTS headers
- Secure cookie flags where needed

### 3. XSS Prevention
- React escapes content by default
- Sanitize user input where needed
- Use Content Security Policy headers

### 4. CSRF Protection
- Stateless API (no session cookies)
- Use CSRF tokens for state-changing operations
- SameSite cookie attribute where applicable

## Testing

### Unit Tests

```typescript
// apps/web/echoarchive-web/src/services/authService.test.ts
describe('AuthService', () => {
  beforeEach(() => {
    sessionStorage.clear();
  });

  test('login redirects to Keycloak', () => {
    const originalLocation = window.location;
    delete (window as any).location;
    window.location = { href: '' } as any;

    const service = new AuthService();
    service.login();

    expect(window.location.href).toContain('auth?client_id=echoarchive-web');
  });

  test('logout clears session', () => {
    sessionStorage.setItem('auth_session', JSON.stringify({
      accessToken: 'test',
      refreshToken: 'test',
      expiry: Date.now() + 3600
    }));

    const service = new AuthService();
    service.logout();

    expect(sessionStorage.getItem('auth_session')).toBeNull();
  });
});
```

### Integration Tests

```typescript
// apps/web/echoarchive-web/src/features/authentication/Authentication.test.tsx
describe('Authentication', () => {
  test('unauthenticated user redirected to login', () => {
    render(<DashboardPage />);
    expect(screen.getByText('Sign in with Keycloak')).toBeInTheDocument();
  });

  test('authenticated user sees dashboard', () => {
    mockAuthService isAuthenticated: true });
    render(<DashboardPage />);
    expect(screen.getByText('EchoArchive Dashboard')).toBeInTheDocument();
  });
});
```