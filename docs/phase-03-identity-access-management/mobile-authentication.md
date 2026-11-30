# Mobile Authentication Implementation

## React Native + Expo Implementation

### Authentication Service

```typescript
// apps/mobile/echoarchive-mobile/src/services/auth/authService.ts
import * as WebBrowser from 'expo-web-browser';
import * as RandomString from 'expo-random';
import * as SecureStore from 'expo-secure-store';
import { makeRedirectUri, useAuthRequest } from 'expo-auth-session';

// Configuration
const discovery = {
  authorizationEndpoint: 'http://localhost:8081/realms/echoarchive/protocol/openid-connect/auth',
  tokenEndpoint: 'http://localhost:8081/realms/echoarchive/protocol/openid-connect/token',
  revocationEndpoint: 'http://localhost:8081/realms/echoarchive/protocol/openid-connect/logout'
};

const clientId = 'echoarchive-mobile';
const redirectUri = makeRedirectUri({
  scheme: 'echoarchive',
  path: 'auth/callback'
});

// PKCE helper
function generatePKCEVerifier(): string {
  const randomValues = RandomString.getRandomBytesAsync(32);
  const text = String.fromCharCode(...new Uint8Array(randomValues));
  return btoa(text).replace(/\+/g, '-').replace(/\//g, '_').replace(/=/g, '');
}

export class AuthService {
  private accessToken: string | null = null;
  private refreshToken: string | null = null;
  private tokenExpiry: number = 0;

  constructor() {
    this.loadTokens();
  }

  async loadTokens(): Promise<void> {
    try {
      const [accessToken, refreshToken, expiry] = await Promise.all([
        SecureStore.getItemAsync('access_token'),
        SecureStore.getItemAsync('refresh_token'),
        SecureStore.getItemAsync('token_expiry')
      ]);

      if (accessToken && expiry) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.tokenExpiry = parseInt(expiry, 10);
      }
    } catch (error) {
      console.error('Failed to load tokens:', error);
    }
  }

  async saveTokens(accessToken: string, refreshToken: string, expiresIn: number): Promise<void> {
    this.accessToken = accessToken;
    this.refreshToken = refreshToken;
    this.tokenExpiry = Date.now() + expiresIn * 1000;

    await Promise.all([
      SecureStore.setItemAsync('access_token', accessToken),
      SecureStore.setItemAsync('refresh_token', refreshToken),
      SecureStore.setItemAsync('token_expiry', this.tokenExpiry.toString())
    ]);
  }

  async login(): Promise<void> {
    const verifier = generatePKCEVerifier();
    const challenge = await this.generateCodeChallenge(verifier);

    // Store verifier for token exchange
    await SecureStore.setItemAsync('pkce_verifier', verifier);

    const authUrl = `${discovery.authorizationEndpoint}?` +
      new URLSearchParams({
        client_id: clientId,
        redirect_uri: redirectUri,
        response_type: 'code',
        code_challenge: challenge,
        code_challenge_method: 'S256',
        scope: 'openid email profile'
      });

    const result = await WebBrowser.openAuthSessionAsync(authUrl, redirectUri);

    if (result.type === 'success') {
      const { url } = result;
      const code = this.extractCodeFromUrl(url);
      await this.exchangeCodeForToken(code);
    }
  }

  private extractCodeFromUrl(url: string): string {
    const params = new URL(url).searchParams;
    return params.get('code') || '';
  }

  private async generateCodeChallenge(verifier: string): Promise<string> {
    const encoder = new TextEncoder();
    const data = encoder.encode(verifier);
    const digest = await global.crypto.subtle.digest('SHA-256', data);
    const base64 = btoa(String.fromCharCode(...new Uint8Array(digest)));
    return base64.replace(/\+/g, '-').replace(/\//g, '_').replace(/=/g, '');
  }

  private async exchangeCodeForToken(code: string): Promise<void> {
    try {
      const verifier = await SecureStore.getItemAsync('pkce_verifier');
      
      const response = await fetch(discovery.tokenEndpoint, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/x-www-form-urlencoded'
        },
        body: new URLSearchParams({
          client_id: clientId,
          grant_type: 'authorization_code',
          code,
          redirect_uri: redirectUri,
          code_verifier: verifier || ''
        })
      });

      if (!response.ok) {
        throw new Error('Token exchange failed');
      }

      const data = await response.json();
      await this.saveTokens(data.access_token, data.refresh_token, data.expires_in);
      await SecureStore.deleteItemAsync('pkce_verifier');
    } catch (error) {
      console.error('Token exchange failed:', error);
      await this.logout();
      throw error;
    }
  }

  async refreshTokens(): Promise<void> {
    if (!this.refreshToken) {
      throw new Error('No refresh token available');
    }

    try {
      const response = await fetch(discovery.tokenEndpoint, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/x-www-form-urlencoded'
        },
        body: new URLSearchParams({
          client_id: clientId,
          grant_type: 'refresh_token',
          refresh_token: this.refreshToken
        })
      });

      if (!response.ok) {
        throw new Error('Token refresh failed');
      }

      const data = await response.json();
      await this.saveTokens(data.access_token, data.refresh_token, data.expires_in);
    } catch (error) {
      console.error('Token refresh failed:', error);
      await this.logout();
      throw error;
    }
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

  async logout(): Promise<void> {
    this.accessToken = null;
    this.refreshToken = null;
    this.tokenExpiry = 0;

    await Promise.all([
      SecureStore.deleteItemAsync('access_token'),
      SecureStore.deleteItemAsync('refresh_token'),
      SecureStore.deleteItemAsync('token_expiry'),
      SecureStore.deleteItemAsync('pkce_verifier')
    ]);
  }

  isAuthenticated(): boolean {
    return this.isTokenValid();
  }
}

// Global instance
export const authService = new AuthService();
```

### React Context

```typescript
// apps/mobile/echoarchive-mobile/src/contexts/AuthContext.tsx
import React, { createContext, useContext, useState, useEffect } from 'react';
import { authService } from '../services/auth/authService';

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
  loading: boolean;
  login: () => Promise<void>;
  logout: () => Promise<void>;
  isAuthenticated: boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<AuthContextType['user']>(null);
  const [organizations, setOrganizations] = useState<AuthContextType['organizations']>([]);
  const [loading, setLoading] = useState(true);
  const [isAuthenticated, setIsAuthenticated] = useState(false);

  useEffect(() => {
    checkAuthentication();
  }, []);

  async function checkAuthentication() {
    if (authService.isAuthenticated()) {
      await loadUserProfile();
    } else {
      setLoading(false);
    }
  }

  async function loadUserProfile() {
    try {
      const token = await authService.getAccessToken();
      const response = await fetch('http://localhost:8080/api/v1/auth/me', {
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
      await authService.logout();
      setIsAuthenticated(false);
    } finally {
      setLoading(false);
    }
  }

  async function login() {
    await authService.login();
    await loadUserProfile();
  }

  async function logout() {
    await authService.logout();
    setUser(null);
    setOrganizations([]);
    setIsAuthenticated(false);
  }

  return (
    <AuthContext.Provider value={{
      user,
      organizations,
      loading,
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

### Login Screen

```typescript
// apps/mobile/echoarchive-mobile/src/app/login/LoginScreen.tsx
import React from 'react';
import { View, Text, Button, ActivityIndicator } from 'react-native';
import { useAuth } from '../../contexts/AuthContext';

export function LoginScreen({ navigation }: { navigation: any }) {
  const { login, loading } = useAuth();

  if (loading) {
    return (
      <View className="flex-1 items-center justify-center">
        <ActivityIndicator size="large" />
      </View>
    );
  }

  return (
    <View className="flex-1 items-center justify-center p-6">
      <Text className="text-3xl font-bold mb-8 text-center">EchoArchive</Text>
      <Text className="text-gray-600 mb-12 text-center">
        Digital cultural heritage preservation platform
      </Text>
      
      <Button
        title="Sign in with Keycloak"
        onPress={() => login()}
        disabled={loading}
      />
      
      <Text className="mt-8 text-center text-sm text-gray-600">
        By signing in, you agree to our Terms of Service and Privacy Policy
      </Text>
    </View>
  );
}
```

### Dashboard Screen

```typescript
// apps/mobile/echoarchive-mobile/src/app/dashboard/DashboardScreen.tsx
import React from 'react';
import { View, Text, FlatList, Button } from 'react-native';
import { useAuth } from '../../contexts/AuthContext';

export function DashboardScreen({ navigation }: { navigation: any }) {
  const { user, organizations, logout } = useAuth();

  if (!user) {
    return null;
  }

  return (
    <View className="flex-1">
      <View className="bg-white p-6 border-b">
        <Text className="text-xl font-semibold">{user.displayName}</Text>
        <Text className="text-gray-600">{user.email}</Text>
        <Button title="Sign out" onPress={() => logout()} />
      </View>

      <View className="flex-1 p-6">
        <Text className="text-lg font-semibold mb-4">My Organizations</Text>

        {organizations.length === 0 ? (
          <Text className="text-center text-gray-600 mt-8">
            No organizations yet. Create or join one to get started.
          </Text>
        ) : (
          <FlatList
            data={organizations}
            keyExtractor={(item) => item.id}
            renderItem={({ item }) => (
              <View className="bg-white p-4 mb-4 rounded-lg shadow">
                <Text className="font-medium">{item.name}</Text>
                <Text className="text-sm text-gray-600">Role: {item.role}</Text>
              </View>
            )}
          />
        )}
      </View>
    </View>
  );
}
```

### App Router with Authentication

```typescript
// apps/mobile/echoarchive-mobile/src/app/App.tsx
import React from 'react';
import { NavigationContainer } from '@react-navigation/native';
import { createNativeStackNavigator } from '@react-navigation/native-stack';
import { AuthProvider, useAuth } from '../contexts/AuthContext';
import { LoginScreen } from './login/LoginScreen';
import { DashboardScreen } from './dashboard/DashboardScreen';

const Stack = createNativeStackNavigator();

function AppNavigator() {
  const { isAuthenticated } = useAuth();

  return (
    <Stack.Navigator>
      {isAuthenticated ? (
        <Stack.Screen name="Dashboard" component={DashboardScreen} />
      ) : (
        <Stack.Screen name="Login" component={LoginScreen} />
      )}
    </Stack.Navigator>
  );
}

export function App() {
  return (
    <AuthProvider>
      <NavigationContainer>
        <AppNavigator />
      </NavigationContainer>
    </AuthProvider>
  );
}
```

## Deep Link Configuration

### Android (android/app/src/main/AndroidManifest.xml)

```xml
<intent-filter android:autoVerify="true">
    <action android:name="android.intent.action.VIEW" />
    <category android:name="android.intent.category.DEFAULT" />
    <category android:name="android.intent.category.BROWSABLE" />
    <data android:scheme="echoarchive" android:host="auth" />
</intent-filter>
```

### iOS (ios/EchoArchive/AppDelegate.mm)

```objective-c
// In application:openURL:options:
if ([url.scheme isEqualToString:@"echoarchive"]) {
  return [RCTLinkingManager application:application openURL:url options:options];
}
```

## Expo SecureStore

Expo SecureStore provides encrypted storage:

```typescript
import * as SecureStore from 'expo-secure-store';

// Store token
await SecureStore.setItemAsync('access_token', token);

// Retrieve token
const token = await SecureStore.getItemAsync('access_token');

// Delete token
await SecureStore.deleteItemAsync('access_token');
```

## Security Considerations

### 1. Token Storage
- Use `expo-secure-store` (iOS Keychain, Android Keystore)
- Never use AsyncStorage for sensitive data
- Clear tokens on logout

### 2. Deep Links
- Use custom scheme (echoarchive://)
- Validate redirect URIs
- Handle deep link security

### 3. Offline Sessions
- Cache tokens securely
- Handle token refresh when offline
- Clear session on app termination

### 4. Session Timeout
- Implement timeout after inactivity
- Clear tokens after timeout
- Require re-authentication

## Testing

### Unit Tests

```typescript
// apps/mobile/echoarchive-mobile/src/services/auth/authService.test.ts
describe('AuthService', () => {
  beforeEach(async () => {
    await SecureStore.deleteItemAsync('access_token');
    await SecureStore.deleteItemAsync('refresh_token');
  });

  test('logout clears all tokens', async () => {
    await SecureStore.setItemAsync('access_token', 'test');
    await SecureStore.setItemAsync('refresh_token', 'test');

    await authService.logout();

    expect(await SecureStore.getItemAsync('access_token')).toBeNull();
  });
});
```

### Integration Tests

```typescript
// apps/mobile/echoarchive-mobile/src/features/authentication/Authentication.test.tsx
describe('Mobile Authentication', () => {
  test('login flow completes successfully', async () => {
    render(<LoginScreen />);
    
    await act(async () => {
      fireEvent(screen.getByText('Sign in with Keycloak'), 'press');
    });
    
    // Verify redirect to Keycloak
    expect(WebBrowser.openAuthSessionAsync).toHaveBeenCalled();
  });
});
```