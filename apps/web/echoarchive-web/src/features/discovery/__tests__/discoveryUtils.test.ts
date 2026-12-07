import test from 'node:test';
import assert from 'node:assert/strict';
import {
  buildExploreQueryParams,
  formatLocationPrivacyBadge,
  formatPrecisionBadge,
  projectToViewportPercent
} from '../utils/discoveryUtils.ts';

test('formatPrecisionBadge preserves uncertainty distinctions without converting to exact dates', () => {
  assert.equal(formatPrecisionBadge('APPROXIMATE'), 'Approximate date');
  assert.equal(formatPrecisionBadge('UNKNOWN'), 'Unknown date');
  assert.equal(formatPrecisionBadge('RANGE'), 'Date range');
});

test('formatLocationPrivacyBadge distinguishes restricted, generalized, and exact locations', () => {
  assert.match(formatLocationPrivacyBadge('EXACT_POINT', false, true), /Restricted location/);
  assert.equal(formatLocationPrivacyBadge('DISTRICT', true, false), 'Generalized (DISTRICT)');
  assert.equal(formatLocationPrivacyBadge('EXACT_POINT', false, false), 'Approved Exact Coordinates');
});

test('projectToViewportPercent clamps coordinates safely inside map canvas', () => {
  const pt = projectToViewportPercent(81.6296, 21.2514, { west: 68, south: 6, east: 98, north: 37 });
  assert.ok(pt.xPct > 4 && pt.xPct < 96);
  assert.ok(pt.yPct > 6 && pt.yPct < 94);
});

test('buildExploreQueryParams includes synchronized bbox, temporal, and region parameters', () => {
  const params = buildExploreQueryParams({
    searchQuery: 'Sohar',
    regionId: 'reg-1',
    languageCode: 'hne',
    historicalPeriodId: 'per-1',
    fromYear: '-300',
    toYear: '1950',
    dateType: 'PRACTICE_PERIOD',
    cluster: true,
    bbox: { west: 80, south: 20, east: 83, north: 23 }
  });
  assert.equal(params.q, 'Sohar');
  assert.equal(params.fromYear, -300);
  assert.equal(params.toYear, 1950);
  assert.equal(params.cluster, true);
});
