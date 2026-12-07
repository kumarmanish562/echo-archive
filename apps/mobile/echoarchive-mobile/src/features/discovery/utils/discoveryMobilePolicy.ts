import type { MobileGeoFeature } from '../types/discovery';

export function isFeatureSafeForOfflineFilterCache(feature: MobileGeoFeature): boolean {
  const vis = String(feature.properties?.visibility ?? 'RESTRICTED');
  return vis === 'PUBLIC_EXACT' || vis === 'PUBLIC_APPROXIMATE';
}

export function filterPublicDiscoveryFeatures(features: MobileGeoFeature[]): MobileGeoFeature[] {
  return features.filter(isFeatureSafeForOfflineFilterCache);
}

export function formatMobilePrecisionLabel(precision: string): string {
  switch (precision) {
    case 'EXACT':
      return 'Exact date';
    case 'APPROXIMATE':
      return 'Approximate';
    case 'RANGE':
      return 'Date range';
    case 'BEFORE':
      return 'Before year';
    case 'AFTER':
      return 'After year';
    case 'CENTURY':
      return 'Century';
    case 'DECADE':
      return 'Decade';
    default:
      return 'Unknown date';
  }
}

export function clampMapPinPosition(lon: number, lat: number, bbox: { west: number; south: number; east: number; north: number }) {
  const lonSpan = bbox.east - bbox.west || 1;
  const latSpan = bbox.north - bbox.south || 1;
  const leftPct = Math.min(92, Math.max(8, ((lon - bbox.west) / lonSpan) * 100));
  const topPct = Math.min(90, Math.max(10, ((bbox.north - lat) / latSpan) * 100));
  return { leftPct: Math.round(leftPct * 10) / 10, topPct: Math.round(topPct * 10) / 10 };
}
