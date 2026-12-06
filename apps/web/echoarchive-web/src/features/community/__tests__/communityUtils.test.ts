import test from 'node:test';
import assert from 'node:assert/strict';
import {
  canEditDiscussionStatus,
  formatContributionStatusBadge,
  formatRecognitionLevel,
  isAnnotationStale,
} from '../utils/communityUtils.ts';

test('formatContributionStatusBadge maps workflow statuses clearly', () => {
  assert.equal(formatContributionStatusBadge('APPROVED').label, 'Approved & Versioned');
  assert.equal(formatContributionStatusBadge('NEEDS_CLARIFICATION').label, 'Clarification Requested');
  assert.equal(formatContributionStatusBadge('SUBMITTED').label, 'In Review');
});

test('isAnnotationStale flags outdated annotation versions safely', () => {
  assert.equal(isAnnotationStale('STALE', 1, 1), true);
  assert.equal(isAnnotationStale('OPEN', 1, 2), true);
  assert.equal(isAnnotationStale('OPEN', 2, 2), false);
  assert.equal(isAnnotationStale('RESOLVED', 1, 2), false);
});

test('canEditDiscussionStatus and formatRecognitionLevel enforce rules cleanly', () => {
  assert.equal(canEditDiscussionStatus('OPEN'), true);
  assert.equal(canEditDiscussionStatus('CLOSED'), false);
  assert.equal(formatRecognitionLevel('COMMUNITY_EXPERT'), 'Community Expert');
  assert.equal(formatRecognitionLevel(undefined), 'New Contributor');
});
