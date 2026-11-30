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
    prompt: 'consent'
  });
  return `${authUrl}?${params.toString()}`;
}