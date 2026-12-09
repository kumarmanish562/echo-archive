import type { MobileRecommendation, MobileResearchPathway } from '../types/discoveryIntelligence';

const MAX_PUBLIC_CACHE_AGE_MS = 10 * 60 * 1000;

export function filterCacheablePublicRecommendations(items: MobileRecommendation[]): MobileRecommendation[] {
  return items.filter((item) => !item.visibility || item.visibility === 'PUBLIC');
}

export function isCacheEntryFresh(cachedAtMs: number, nowMs: number = Date.now()): boolean {
  return nowMs - cachedAtMs <= MAX_PUBLIC_CACHE_AGE_MS && nowMs >= cachedAtMs;
}

export function isPathwaySafeToCache(pathway: MobileResearchPathway): boolean {
  return pathway.visibility === 'PUBLIC';
}

export function formatMobileDialectLabel(item: Pick<MobileRecommendation, 'originalLanguage' | 'dialect'>): string {
  const lang = item.originalLanguage || 'unknown';
  return item.dialect ? `${lang} · ${item.dialect}` : lang;
}
