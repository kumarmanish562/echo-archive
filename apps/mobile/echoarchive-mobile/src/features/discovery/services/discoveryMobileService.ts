import type { MobileGeoFeature, MobileRegion, MobileSavedView, MobileTimelineEntry } from '../types/discovery';

const API_BASE = process.env.EXPO_PUBLIC_API_URL || 'http://localhost:8080/api/v1';

export const discoveryMobileService = {
  async explore(token: string, params: { q?: string; regionId?: string; fromYear?: string; toYear?: string; cluster?: boolean }) {
    const qs = new URLSearchParams();
    qs.set('west', '68');
    qs.set('south', '6');
    qs.set('east', '98');
    qs.set('north', '37');
    if (params.cluster) qs.set('cluster', 'true');
    if (params.q?.trim()) qs.set('q', params.q.trim());
    if (params.regionId) qs.set('regionId', params.regionId);
    if (params.fromYear) qs.set('fromYear', params.fromYear);
    if (params.toYear) qs.set('toYear', params.toYear);

    const res = await fetch(`${API_BASE}/discovery/explore?${qs.toString()}`, {
      headers: { Authorization: `Bearer ${token}` }
    });
    if (!res.ok) throw new Error(`Discovery explore failed: ${res.status}`);
    return (await res.json()) as { map: { features: MobileGeoFeature[] }; timeline: MobileTimelineEntry[] };
  },

  async listRegions(token: string) {
    const res = await fetch(`${API_BASE}/discovery/regions?limit=30`, {
      headers: { Authorization: `Bearer ${token}` }
    });
    if (!res.ok) throw new Error(`Regions fetch failed: ${res.status}`);
    return (await res.json()) as MobileRegion[];
  },

  async listSavedViews(token: string) {
    const res = await fetch(`${API_BASE}/discovery/saved-views`, {
      headers: { Authorization: `Bearer ${token}` }
    });
    if (!res.ok) throw new Error(`Saved views fetch failed: ${res.status}`);
    return (await res.json()) as MobileSavedView[];
  }
};
