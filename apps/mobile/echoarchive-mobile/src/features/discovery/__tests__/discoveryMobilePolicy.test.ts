import test from 'node:test';
import assert from 'node:assert/strict';
import {
  clampMapPinPosition,
  filterPublicDiscoveryFeatures,
  formatMobilePrecisionLabel
} from '../utils/discoveryMobilePolicy.ts';

test('filterPublicDiscoveryFeatures permits only public display features for offline cache', () => {
  const safe = filterPublicDiscoveryFeatures([
    { type: 'Feature', geometry: { type: 'Point', coordinates: [81.6, 21.2] }, properties: { visibility: 'PUBLIC_APPROXIMATE' } },
    { type: 'Feature', geometry: { type: 'Point', coordinates: [81.9, 19.1] }, properties: { visibility: 'RESTRICTED' } },
    { type: 'Feature', geometry: { type: 'Point', coordinates: [81.7, 21.3] }, properties: { visibility: 'ORGANIZATION_ONLY' } }
  ]);
  assert.equal(safe.length, 1);
});

test('formatMobilePrecisionLabel preserves uncertainty labels cleanly', () => {
  assert.equal(formatMobilePrecisionLabel('APPROXIMATE'), 'Approximate');
  assert.equal(formatMobilePrecisionLabel('UNKNOWN'), 'Unknown date');
});

test('clampMapPinPosition bounds pin offsets safely inside mobile map canvas', () => {
  const pos = clampMapPinPosition(81.6296, 21.2514, { west: 68, south: 6, east: 98, north: 37 });
  assert.ok(pos.leftPct >= 8 && pos.leftPct <= 92);
  assert.ok(pos.topPct >= 10 && pos.topPct <= 90);
});
