import { authService } from '../../authentication/services/authService';
import type { MobileMatchedChunk, MobileSearchResponse, SearchMode } from '../types/search';
import { buildSearchCacheKey, isEligibleForPublicCache } from '../utils/cachePolicy';

export { isEligibleForPublicCache };

const API_BASE_URL = 'http://localhost:8080/api/v1';
const PUBLIC_CACHE_TTL_MS = 5 * 60 * 1000;

interface CacheEntry {
  expiresAt: number;
  data: MobileSearchResponse;
}

// In-memory cache restricted strictly to permitted public metadata only.
const publicMetadataCache = new Map<string, CacheEntry>();

export function clearSearchCache(): void {
  publicMetadataCache.clear();
}

export const mobileSearchService = {
  async search(params: {
    query: string;
    mode?: SearchMode;
    languageCode?: string;
    allowPublicCache?: boolean;
  }): Promise<MobileSearchResponse> {
    const mode = params.mode || 'HYBRID';
    const cacheKey = buildSearchCacheKey(mode, params.languageCode, params.query);

    if (params.allowPublicCache) {
      const cached = publicMetadataCache.get(cacheKey);
      if (cached && cached.expiresAt > Date.now()) {
        return cached.data;
      }
    }

    const token = await authService.getAccessToken();
    const response = await fetch(`${API_BASE_URL}/search`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      body: JSON.stringify({
        query: params.query,
        mode,
        languageCodes: params.languageCode ? [params.languageCode] : [],
        groupByRecord: true,
        page: 0,
        size: 15,
      }),
    });

    if (!response.ok) {
      throw new Error(`Search failed with status ${response.status}`);
    }

    const data = (await response.json()) as MobileSearchResponse;

    if (params.allowPublicCache && isEligibleForPublicCache(data)) {
      publicMetadataCache.set(cacheKey, {
        expiresAt: Date.now() + PUBLIC_CACHE_TTL_MS,
        data,
      });
    }

    return data;
  },

  async fetchSourceChunks(sourceType: string, sourceId: string): Promise<MobileMatchedChunk[]> {
    const token = await authService.getAccessToken();
    const response = await fetch(`${API_BASE_URL}/search/sources/${sourceType}/${sourceId}`, {
      headers: {
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
    });
    if (!response.ok) {
      throw new Error(`Unable to load source (${response.status})`);
    }
    return (await response.json()) as MobileMatchedChunk[];
  },
};
