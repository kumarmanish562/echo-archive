import test from 'node:test';
import assert from 'node:assert/strict';
import { buildCitationSourcePath, describeAnswerStatus, generateIdempotencyKey } from '../utils/citationUtils.ts';
import type { CitationDto } from '../types/ai.ts';

test('buildCitationSourcePath builds deep-links for PDF pages and timestamps', () => {
  const cit: CitationDto = {
    id: 'cit-uuid',
    citationId: 'citation-1',
    recordId: 'rec-9',
    chunkId: 'chk-1',
    sourceType: 'PDF_DOCUMENT',
    sourceId: 'src-pdf-1',
    sourceVersion: 2,
    title: 'Folk Manuscripts',
    languageCode: 'hi',
    translatedSource: false,
    sourceReference: {
      sourceType: 'PDF_DOCUMENT',
      sourceId: 'src-pdf-1',
      sourceVersion: 2,
      archiveRecordId: 'rec-9',
      organizationId: 'org-1',
      languageCode: 'hi',
      pageNumber: 7,
      deepLinkAnchor: '#page=7',
    },
  };
  assert.equal(buildCitationSourcePath(cit), '/search/sources/PDF_DOCUMENT/src-pdf-1?page=7&recordId=rec-9#page=7');
});

test('describeAnswerStatus returns distinct epistemic labels', () => {
  assert.equal(describeAnswerStatus('SUPPORTED').label, 'Evidence Grounded');
  assert.equal(describeAnswerStatus('INSUFFICIENT_EVIDENCE').label, 'Insufficient Evidence');
  assert.equal(describeAnswerStatus('CONFLICTING_SOURCES').label, 'Sources Disagree');
  assert.equal(describeAnswerStatus('RESTRICTED').label, 'Access Restricted');
});

test('generateIdempotencyKey creates unique non-empty keys', () => {
  const k1 = generateIdempotencyKey();
  const k2 = generateIdempotencyKey();
  assert.ok(k1.length > 8);
  assert.notEqual(k1, k2);
});
