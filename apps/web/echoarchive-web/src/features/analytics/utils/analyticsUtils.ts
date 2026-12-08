import type { DimensionCount } from '../types/analytics';

export function formatMetricRate(rate: number | null | undefined): string {
  if (rate === null || rate === undefined || Number.isNaN(rate)) {
    return 'N/A';
  }
  return `${rate.toFixed(1)}%`;
}

export function formatDimensionCount(item: DimensionCount): string {
  if (item.suppressed || item.count === null) {
    return 'Suppressed (privacy)';
  }
  return item.count.toLocaleString();
}

export function formatStorageMb(bytes: number): string {
  if (!bytes || bytes <= 0) return '0 MB';
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

export function buildOrganizationAnalyticsParams(params: {
  organizationId: string;
  from?: string;
  to?: string;
  collectionId?: string;
  languageCode?: string;
}): Record<string, string> {
  const out: Record<string, string> = { organizationId: params.organizationId };
  if (params.from) out.from = params.from;
  if (params.to) out.to = params.to;
  if (params.collectionId) out.collectionId = params.collectionId;
  if (params.languageCode) out.languageCode = params.languageCode;
  return out;
}
