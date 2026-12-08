import test from 'node:test';
import assert from 'node:assert/strict';
import {
  formatMobileAnalyticsRate,
  formatSuppressedOrCount,
  isAnalyticsOfflineCacheAllowed
} from '../utils/analyticsMobilePolicy.ts';

test('isAnalyticsOfflineCacheAllowed strictly forbids caching organization, personal, or platform analytics', () => {
  assert.equal(isAnalyticsOfflineCacheAllowed('PUBLIC'), true);
  assert.equal(isAnalyticsOfflineCacheAllowed('ORGANIZATION'), false);
  assert.equal(isAnalyticsOfflineCacheAllowed('PERSONAL'), false);
  assert.equal(isAnalyticsOfflineCacheAllowed('PLATFORM'), false);
});

test('formatMobileAnalyticsRate and formatSuppressedOrCount handle zero denominators and suppression', () => {
  assert.equal(formatMobileAnalyticsRate(null), 'N/A');
  assert.equal(formatMobileAnalyticsRate(88.88), '88.9%');
  assert.equal(formatSuppressedOrCount(null, true), 'Suppressed');
  assert.equal(formatSuppressedOrCount(15, false), '15');
});
