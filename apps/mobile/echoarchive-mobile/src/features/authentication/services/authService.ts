import * as WebBrowser from 'expo-web-browser';
import * as RandomString from 'expo-random';
import * as SecureStore from 'expo-secure-store';
import { makeRedirectUri } from 'expo-auth-session';

export const KEYCLOAK_URL = 'http://localhost:8081';
export const CLIENT_ID = 'echoarchive-mobile';
export const REDIRECT_URI = makeRedirectUri({
  scheme: 'echoarchive',
  path: 'auth/callback'
});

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
    const verifier = await this.generatePKCEVerifier();
    const challenge = await this.generateCodeChallenge(verifier);

    await SecureStore.setItemAsync('pkce_verifier', verifier);

    const authUrl = `${KEYCLOAK_URL}/realms/echoarchive/protocol/openid-connect/auth?` +
      new URLSearchParams({
        client_id: CLIENT_ID,
        redirect_uri: REDIRECT_URI,
        response_type: 'code',
        code_challenge: challenge,
        code_challenge_method: 'S256',
        scope: 'openid email profile'
      });

    const result = await WebBrowser.openAuthSessionAsync(authUrl, REDIRECT_URI);

    if (result.type === 'success') {
      const { url } = result;
      const code = this.extractCodeFromUrl(url);
      await this.exchangeCodeForToken(code);
    } else if (result.type === 'cancel') {
      throw new Error('Authentication cancelled');
    }
  }

  private extractCodeFromUrl(url: string): string {
    const params = new URL(url).searchParams;
    return params.get('code') || '';
  }

  private async generatePKCEVerifier(): Promise<string> {
    const randomValues = await RandomString.getRandomBytesAsync(32);
    const text = String.fromCharCode(...new Uint8Array(randomValues));
    return btoa(text).replace(/\+/g, '-').replace(/\//g, '_').replace(/=/g, '');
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
      const response = await fetch(`${KEYCLOAK_URL}/realms/echoarchive/protocol/openid-connect/token`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/x-www-form-urlencoded'
        },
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
    return Date.now() > (this.tokenExpiry - 30000);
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

export const authService = new AuthService();