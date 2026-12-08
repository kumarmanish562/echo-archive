export function formatMobileAnalyticsRate(rate: number | null | undefined): string {
  if (rate === null || rate === undefined || Number.isNaN(rate)) {
    return 'N/A';
  }
  return `${rate.toFixed(1)}%`;
}

export function isAnalyticsOfflineCacheAllowed(scope: 'PUBLIC' | 'PERSONAL' | 'ORGANIZATION' | 'PLATFORM'): boolean {
  return scope === 'PUBLIC';
}

export function formatSuppressedOrCount(count: number | null, suppressed: boolean): string {
  return suppressed || count === null ? 'Suppressed' : String(count);
}
