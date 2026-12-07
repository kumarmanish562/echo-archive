import { api } from '../../../services/api';
import type {
  CombinedDiscoveryResult,
  CulturalRelationship,
  DiscoveryFilterState,
  GeographicNameVariant,
  GeographicRegion,
  HistoricalPeriodSummary,
  RegionSummary,
  SavedDiscoveryView
} from '../types/discovery';
import { buildExploreQueryParams } from '../utils/discoveryUtils';

export const discoveryApi = {
  explore: (filters: DiscoveryFilterState) =>
    api.get<CombinedDiscoveryResult>('/discovery/explore', {
      params: buildExploreQueryParams(filters)
    }),

  listRegions: (params?: { regionType?: string; countryCode?: string; q?: string }) =>
    api.get<GeographicRegion[]>('/discovery/regions', { params }),

  getRegionSummary: (regionId: string) =>
    api.get<RegionSummary>(`/discovery/regions/${regionId}`),

  searchPlaceSuggestions: (q: string) =>
    api.get<GeographicNameVariant[]>('/discovery/geographic-suggestions', { params: { q, limit: 15 } }),

  listPeriods: () =>
    api.get<HistoricalPeriodSummary[]>('/discovery/timeline/periods'),

  getRecordRelationships: (recordId: string) =>
    api.get<CulturalRelationship[]>(`/discovery/records/${recordId}/relationships`),

  listSavedViews: () =>
    api.get<SavedDiscoveryView[]>('/discovery/saved-views'),

  createSavedView: (name: string, filterState: Record<string, unknown>, viewport: Record<string, unknown>) =>
    api.post<SavedDiscoveryView>('/discovery/saved-views', { name, filterState, viewport }),

  deleteSavedView: (viewId: string) =>
    api.delete(`/discovery/saved-views/${viewId}`)
};
