import test from 'node:test';
import assert from 'node:assert/strict';
import {
  buildSourceViewerUrl,
  formatTimestamp,
  parseHighlightedExcerpt,
} from '../utils/searchFormatting.ts';
import type { MatchedChunk } from '../types/search.ts';

test('parseHighlightedExcerpt splits mark tags safely without executing markup', () => {
  const segments = parseHighlightedExcerpt(
    'Oral <mark>Pandvani</mark> tradition &lt;script&gt;alert(1)&lt;/script&gt; in <mark>Chhattisgarh</mark>.'
  );

  assert.deepEqual(segments, [
    { text: 'Oral ', highlighted: false },
    { text: 'Pandvani', highlighted: true },
    { text: ' tradition &lt;script&gt;alert(1)&lt;/script&gt; in ', highlighted: false },
    { text: 'Chhattisgarh', highlighted: true },
    { text: '.', highlighted: false },
  ]);
});

test('formatTimestamp converts milliseconds to mm:ss', () => {
  assert.equal(formatTimestamp(0), '0:00');
  assert.equal(formatTimestamp(65000), '1:05');
  assert.equal(formatTimestamp(-500), '0:00');
});

test('buildSourceViewerUrl preserves PDF page and timestamp anchors', () => {
  const pdfChunk: MatchedChunk = {
    chunkId: 'chunk-1',
    sourceType: 'PDF_DOCUMENT',
    sourceId: 'src-pdf',
    sourceVersion: 2,
    chunkType: 'PDF_PAGE',
    languageCode: 'hi',
    excerpt: 'Sample',
    highlightedExcerpt: 'Sample',
    score: 0.9,
    keywordScore: 0.5,
    semanticScore: 0.8,
    keywordRank: 1,
    semanticRank: 1,
    matchedModes: ['KEYWORD', 'SEMANTIC'],
    sourceReference: {
      sourceType: 'PDF_DOCUMENT',
      sourceId: 'src-pdf',
      sourceVersion: 2,
      archiveRecordId: 'rec-1',
      organizationId: 'org-1',
      languageCode: 'hi',
      pageNumber: 14,
      deepLinkAnchor: '#page=14',
    },
    provenance: { verificationStatus: 'VERIFIED' },
  };

  assert.equal(
    buildSourceViewerUrl(pdfChunk),
    '/search/sources/PDF_DOCUMENT/src-pdf?page=14&recordId=rec-1#page=14'
  );
});
