import test from 'node:test';
import assert from 'node:assert/strict';
import {
  describeMobileAnswerStatus,
  extractCitationNavParams,
  filterSafeConversationMetadata,
} from '../utils/aiMobilePolicy.ts';
import type { MobileCitation } from '../types/ai.ts';

test('filterSafeConversationMetadata excludes DELETED conversations and retains metadata only', () => {
  const safe = filterSafeConversationMetadata([
    { id: 'c1', title: 'Hareli Festival', preferredLanguage: 'en', status: 'ACTIVE', updatedAt: '2026-12-05T00:00:00Z' },
    { id: 'c2', title: 'Secret Deleted', preferredLanguage: 'hi', status: 'DELETED', updatedAt: '2026-12-05T00:00:00Z' },
  ]);
  assert.equal(safe.length, 1);
  assert.equal(safe[0].id, 'c1');
});

test('describeMobileAnswerStatus maps epistemic answer statuses accurately', () => {
  assert.equal(describeMobileAnswerStatus('SUPPORTED'), 'Grounded in Archive');
  assert.equal(describeMobileAnswerStatus('INSUFFICIENT_EVIDENCE'), 'Insufficient Evidence');
  assert.equal(describeMobileAnswerStatus('CONFLICTING_SOURCES'), 'Sources Disagree');
  assert.equal(describeMobileAnswerStatus('RESTRICTED'), 'Access Restricted');
});

test('extractCitationNavParams forwards page and timestamp anchors safely', () => {
  const cit: MobileCitation = {
    id: 'cit-1',
    citationId: 'citation-1',
    recordId: 'rec-1',
    chunkId: 'chk-1',
    sourceType: 'MEDIA_TRANSCRIPT',
    sourceId: 'src-audio',
    sourceVersion: 1,
    title: 'Wedding Oral History',
    languageCode: 'hne',
    translatedSource: true,
    sourceReference: {
      sourceType: 'MEDIA_TRANSCRIPT',
      sourceId: 'src-audio',
      sourceVersion: 1,
      organizationId: 'org-1',
      languageCode: 'hne',
      startTimeMs: 42000,
    },
  };
  const nav = extractCitationNavParams(cit);
  assert.equal(nav.citationId, 'cit-1');
  assert.equal(nav.startTimeMs, 42000);
  assert.equal(nav.sourceType, 'MEDIA_TRANSCRIPT');
});
