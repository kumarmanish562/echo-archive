import type { MobileSearchResponse, SearchMode } from '../types/search';

const PUBLIC_CACHEABLE_RIGHTS = new Set(['PUBLIC_DOMAIN', 'CC-BY', 'OPEN']);

export function buildSearchCacheKey(mode: SearchMode, languageCode: string | undefined, query: string): string {
  return `${mode}:${languageCode || 'all'}:${query.trim().toLowerCase()}`;
}

/**
 * Only explicitly public-rights metadata may enter offline/in-memory cache.
 * Empty or missing rights metadata, restricted cultural items, or org-private
 * records are never cached without explicit authorization.
 */
export function isEligibleForPublicCache(response: MobileSearchResponse): boolean {
  if (!response.results || response.results.length === 0) {
    return false;
  }
  return response.results.every((item) => {
    const rights = item.provenance?.rightsReference;
    return typeof rights === 'string' && PUBLIC_CACHEABLE_RIGHTS.has(rights);
  });
}
