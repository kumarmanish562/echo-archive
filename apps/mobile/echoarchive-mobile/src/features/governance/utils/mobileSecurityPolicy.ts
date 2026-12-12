const ALLOWED_CALLBACK_PREFIXES = ['echoarchive://auth/callback', 'exp://', 'http://localhost:', 'https://'];

export function isValidAuthDeepLink(url: string): boolean {
  const trimmed = (url || '').trim();
  if (!trimmed || trimmed.toLowerCase().startsWith('javascript:') || trimmed.includes('..')) {
    return false;
  }
  return ALLOWED_CALLBACK_PREFIXES.some((prefix) => trimmed.startsWith(prefix));
}

export function isOfflineCachePermitted(classification: string, isAuthenticated: boolean): boolean {
  if (!isAuthenticated && classification !== 'PUBLIC') {
    return false;
  }
  return classification === 'PUBLIC';
}
