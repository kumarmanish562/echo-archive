import test from 'node:test';
import assert from 'node:assert/strict';
import {
  filterCacheablePublicRecommendations,
  formatMobileDialectLabel,
  isCacheEntryFresh,
  isPathwaySafeToCache
} from '../utils/discoveryIntelligenceMobilePolicy.ts';

test('mobile policy never caches restricted recommendations or private pathways', () => {
  const filtered = filterCacheablePublicRecommendations([
    {
      itemId: '1', archiveRecordId: 'r1', title: 'Public Song', recommendationType: 'PERSONALIZED',
      score: 0.9, reasons: [], visibility: 'PUBLIC'
    },
    {
      itemId: '2', archiveRecordId: 'r2', title: 'Restricted Ceremony', recommendationType: 'RELATED_RECORDS',
      score: 0.8, reasons: [], visibility: 'RESTRICTED'
    }
  ]);
  assert.equal(filtered.length, 1);
  assert.equal(filtered[0].archiveRecordId, 'r1');

  assert.equal(isPathwaySafeToCache({ id: 'p1', title: 'Pub', visibility: 'PUBLIC', nodes: [] }), true);
  assert.equal(isPathwaySafeToCache({ id: 'p2', title: 'Priv', visibility: 'PRIVATE', nodes: [] }), false);
});

test('mobile policy preserves dialect labels and validates TTL freshness', () => {
  assert.equal(formatMobileDialectLabel({ originalLanguage: 'hne', dialect: 'Chhattisgarhi' }), 'hne · Chhattisgarhi');
  const now = 1_000_000;
  assert.equal(isCacheEntryFresh(now - 60_000, now), true);
  assert.equal(isCacheEntryFresh(now - 900_000, now), false);
});
