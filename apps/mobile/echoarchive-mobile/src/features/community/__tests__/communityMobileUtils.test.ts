import test from 'node:test';
import assert from 'node:assert/strict';
import { buildSubmissionIdempotencyKey, formatContributionLabel } from '../utils/communityMobileUtils.ts';

test('formatContributionLabel produces readable mobile badges', () => {
  assert.equal(formatContributionLabel('APPROVED'), 'Approved');
  assert.equal(formatContributionLabel('NEEDS_CLARIFICATION'), 'Needs Clarification');
  assert.equal(formatContributionLabel('SUBMITTED'), 'Pending Review');
});

test('buildSubmissionIdempotencyKey deterministically anchors record and nonce', () => {
  const k1 = buildSubmissionIdempotencyKey('12345678-aaaa-bbbb', 'Add Harvest Context', '100');
  const k2 = buildSubmissionIdempotencyKey('12345678-aaaa-bbbb', 'Add Harvest Context', '100');
  assert.equal(k1, k2);
  assert.ok(k1.startsWith('mob-12345678-add-harvest-context'));
});
