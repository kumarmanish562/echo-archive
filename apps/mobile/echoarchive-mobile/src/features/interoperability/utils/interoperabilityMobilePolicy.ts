import type { MobileConnection, MobileIiifManifest } from '../types/interoperability';

export function isIiifManifestSafeForDisplay(manifest: Pick<MobileIiifManifest, 'label' | 'canvases'>): boolean {
  return Boolean(manifest.label && manifest.canvases && manifest.canvases.length > 0);
}

export function isMobileConnectionSensitiveConfigStripped(conn: Record<string, unknown>): boolean {
  return !('encryptedSecret' in conn) && !('credentialSecret' in conn);
}

export function formatMobileConnectionSummary(conn: Pick<MobileConnection, 'protocol' | 'healthStatus'>): string {
  return `${conn.protocol} · ${conn.healthStatus}`;
}
