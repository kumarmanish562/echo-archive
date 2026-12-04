import test from 'node:test';
import assert from 'node:assert/strict';
import { buildSearchCacheKey, isEligibleForPublicCache } from '../utils/cachePolicy.ts';
import type { MobileSearchResponse } from '../types/search.ts';

function sampleResponse(rightsReference?: string): MobileSearchResponse {
  return {
    query: 'pandvani',
    mode: 'HYBRID',
    totalHits: 1,
    totalGroups: 1,
    page: 0,
    size: 15,
    latencyMs: 12,
    results: [
      {
        groupId: 'grp-1',
        organizationId: 'org-1',
        title: 'Pandvani Oral Epic',
        primaryLanguageCode: 'hne',
        topScore: 0.8,
        matchedChunkCount: 1,
        provenance: {
          verificationStatus: 'VERIFIED',
          rightsReference,
        },
        chunks: [],
      },
    ],
  };
}

test('isEligibleForPublicCache permits only explicit PUBLIC_DOMAIN, CC-BY, and OPEN results', () => {
  assert.equal(isEligibleForPublicCache(sampleResponse('PUBLIC_DOMAIN')), true);
  assert.equal(isEligibleForPublicCache(sampleResponse('CC-BY')), true);
  assert.equal(isEligibleForPublicCache(sampleResponse('OPEN')), true);
});

test('isEligibleForPublicCache blocks restricted, missing, or empty rights metadata', () => {
  assert.equal(isEligibleForPublicCache(sampleResponse('SACRED_RESTRICTED')), false);
  assert.equal(isEligibleForPublicCache(sampleResponse('CONFIDENTIAL')), false);
  assert.equal(isEligibleForPublicCache(sampleResponse(undefined)), false);
  assert.equal(
    isEligibleForPublicCache({
      query: 'test',
      mode: 'HYBRID',
      totalHits: 0,
      totalGroups: 0,
      page: 0,
      size: 15,
      latencyMs: 1,
      results: [],
    }),
    false
  );
});

test('buildSearchCacheKey normalizes mode, language, and trimmed query', () => {
  assert.equal(buildSearchCacheKey('HYBRID', 'hi', '  Sohar '), 'HYBRID:hi:sohar');
  assert.equal(buildSearchCacheKey('SEMANTIC', undefined, 'Folklore'), 'SEMANTIC:all:folklore');
});
