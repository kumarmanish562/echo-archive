import test from 'node:test';
import assert from 'node:assert/strict';
import { isOfflineCachePermitted, isValidAuthDeepLink } from '../utils/mobileSecurityPolicy.ts';

test('mobile security policy validates deep links and blocks restricted offline caching', () => {
  assert.equal(isValidAuthDeepLink('echoarchive://auth/callback?code=abc'), true);
  assert.equal(isValidAuthDeepLink('javascript:alert(1)'), false);
  assert.equal(isValidAuthDeepLink('https://evil.example/../../callback'), false);
  assert.equal(isOfflineCachePermitted('PUBLIC', true), true);
  assert.equal(isOfflineCachePermitted('SENSITIVE', true), false);
  assert.equal(isOfflineCachePermitted('RESTRICTED', false), false);
});
