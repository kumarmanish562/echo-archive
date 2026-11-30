import { KEYCLOAK_URL, CLIENT_ID, REDIRECT_URI } from '../lib/authConfig';
import { generatePKCEVerifier, generateCodeChallenge } from '../lib/pkce';

export class AuthService {
  private accessToken: string | null = null;
  private refreshToken: string | null = null;
  private tokenExpiry: number = 0;

  constructor() {
    const saved = sessionStorage.getItem('auth_session');
    if (saved) {
      const { accessToken, refreshToken, expiry } = JSON.parse(saved);
      this.accessToken = accessToken;
      this.refreshToken = refreshToken;
      this.tokenExpiry = expiry;
    }
  }

  async login(): Promise<void> {
    const verifier = generatePKCEVerifier();
    const challenge = await generateCodeChallenge(verifier);
    
    sessionStorage.setItem('pkce_verifier', verifier);
    
    const params = new URLSearchParams({
      client_id: CLIENT_ID,
      redirect_uri: REDIRECT_URI,
      response_type: 'code',
      code_challenge: challenge,
      code_challenge_method: 'S256',
      scope: 'openid email profile'
    });
    
    window.location.href = `${KEYCLOAK_URL}/realms/echoarchive/protocol/openid-connect/auth?${params.toString()}`;
  }

  async handleCallback(code: string): Promise<void> {
    try {
      const verifier = sessionStorage.getItem('pkce_verifier');
      
      const response = await fetch(`${KEYCLOAK_URL}/realms/echoarchive/protocol/openid-connect/token`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: new URLSearchParams({
          client_id: CLIENT_ID,
          grant_type: 'authorization_code',
          code,
          redirect_uri: REDIRECT_URI,
          code_verifier: verifier || ''
        })
      });

      if (!response.ok) {
        throw new Error('Token exchange failed');
      }

      const data = await response.json();
      this.setTokens(data.access_token, data.refresh_token, data.expires_in);
      
      sessionStorage.removeItem('pkce_verifier');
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
    return Date.now() > (this.tokenExpiry - 30000);
  }

  private async refreshTokens(): Promise<void> {
    if (!this.refreshToken) {
      throw new Error('No refresh token available');
    }

    try {
      const response = await fetch(`${KEYCLOAK_URL}/realms/echoarchive/protocol/openid-connect/token`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: new URLSearchParams({
          client_id: CLIENT_ID,
          grant_type: 'refresh_token',
          refresh_token: this.refreshToken
        })
      });

      if (!response.ok) {
        throw new Error('Token refresh failed');
      }

      const data = await response.json();
      this.setTokens(data.access_token, data.refresh_token, data.expires_in);
    } catch (error) {
      console.error('Token refresh failed:', error);
      this.logout();
      throw error;
    }
  }

  async logout(): Promise<void> {
    this.accessToken = null;
    this.refreshToken = null;
    this.tokenExpiry = 0;
    sessionStorage.removeItem('auth_session');
    sessionStorage.removeItem('pkce_verifier');
    
    window.location.href = `${KEYCLOAK_URL}/realms/echoarchive/protocol/openid-connect/logout?redirect_uri=${encodeURIComponent(REDIRECT_URI)}`;
  }

  isAuthenticated(): boolean {
    return this.isTokenValid();
  }
}

export const authService = new AuthService();