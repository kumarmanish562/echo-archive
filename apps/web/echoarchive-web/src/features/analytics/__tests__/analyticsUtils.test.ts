import test from 'node:test';
import assert from 'node:assert/strict';
import {
  buildOrganizationAnalyticsParams,
  formatDimensionCount,
  formatMetricRate,
  formatStorageMb
} from '../utils/analyticsUtils.ts';

test('formatMetricRate displays N/A cleanly when denominator was zero', () => {
  assert.equal(formatMetricRate(null), 'N/A');
  assert.equal(formatMetricRate(undefined), 'N/A');
  assert.equal(formatMetricRate(67.24), '67.2%');
});

test('formatDimensionCount honors small-group privacy suppression', () => {
  assert.equal(
    formatDimensionCount({ dimensionKey: 's', dimensionLabel: 'Secret', count: null, suppressed: true, note: null }),
    'Suppressed (privacy)'
  );
  assert.equal(
    formatDimensionCount({ dimensionKey: 'r', dimensionLabel: 'Raipur', count: 42, suppressed: false, note: null }),
    '42'
  );
});

test('formatStorageMb and buildOrganizationAnalyticsParams format scoped parameters', () => {
  assert.equal(formatStorageMb(1048576), '1.0 MB');
  const p = buildOrganizationAnalyticsParams({ organizationId: 'org-1', from: '2026-01-01', to: '2026-12-31' });
  assert.equal(p.organizationId, 'org-1');
  assert.equal(p.from, '2026-01-01');
});
