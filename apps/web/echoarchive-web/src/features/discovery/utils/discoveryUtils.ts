import type { BoundingBox, DatePrecision, DiscoveryFilterState, GeographicPrecision } from '../types/discovery';

export function formatPrecisionBadge(precision: DatePrecision): string {
  switch (precision) {
    case 'EXACT':
      return 'Exact date';
    case 'APPROXIMATE':
      return 'Approximate date';
    case 'BEFORE':
      return 'Before year';
    case 'AFTER':
      return 'After year';
    case 'RANGE':
      return 'Date range';
    case 'CENTURY':
      return 'Century';
    case 'DECADE':
      return 'Decade';
    case 'UNKNOWN':
    default:
      return 'Unknown date';
  }
}

export function formatLocationPrivacyBadge(
  precision: GeographicPrecision | string,
  generalized: boolean,
  restricted: boolean
): string {
  if (restricted) {
    return 'Restricted location (coordinates hidden)';
  }
  if (generalized) {
    return `Generalized (${precision})`;
  }
  return precision === 'EXACT_POINT' ? 'Approved Exact Coordinates' : `Location Precision: ${precision}`;
}

export function projectToViewportPercent(
  lon: number,
  lat: number,
  bbox: BoundingBox
): { xPct: number; yPct: number } {
  const lonSpan = bbox.east - bbox.west || 1;
  const latSpan = bbox.north - bbox.south || 1;
  const xRaw = ((lon - bbox.west) / lonSpan) * 100;
  const yRaw = ((bbox.north - lat) / latSpan) * 100;
  return {
    xPct: Math.min(96, Math.max(4, Math.round(xRaw * 100) / 100)),
    yPct: Math.min(94, Math.max(6, Math.round(yRaw * 100) / 100))
  };
}

export function buildExploreQueryParams(filters: DiscoveryFilterState): Record<string, unknown> {
  const params: Record<string, unknown> = {
    west: filters.bbox.west,
    south: filters.bbox.south,
    east: filters.bbox.east,
    north: filters.bbox.north,
    cluster: filters.cluster
  };
  if (filters.searchQuery.trim()) params.q = filters.searchQuery.trim();
  if (filters.regionId) params.regionId = filters.regionId;
  if (filters.languageCode) params.languageCodes = filters.languageCode;
  if (filters.historicalPeriodId) params.historicalPeriodIds = filters.historicalPeriodId;
  if (filters.fromYear.trim()) params.fromYear = Number(filters.fromYear.trim());
  if (filters.toYear.trim()) params.toYear = Number(filters.toYear.trim());
  if (filters.dateType) params.dateTypes = filters.dateType;
  return params;
}
