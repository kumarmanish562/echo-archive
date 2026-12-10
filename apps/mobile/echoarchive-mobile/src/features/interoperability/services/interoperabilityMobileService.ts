import { authService } from '../../authentication/services/authService';
import type { MobileConnection, MobileIiifManifest, MobileImportItem } from '../types/interoperability';

const API_BASE = process.env.EXPO_PUBLIC_API_URL || 'http://localhost:8080/api/v1';

async function authHeaders(): Promise<Record<string, string>> {
  const token = await authService.getAccessToken();
  return token ? { Authorization: `Bearer ${token}` } : {};
}

export const interoperabilityMobileService = {
  async listConnections(): Promise<MobileConnection[]> {
    const headers = await authHeaders();
    const res = await fetch(`${API_BASE}/interoperability/integrations`, { headers });
    if (!res.ok) throw new Error(`Connections fetch failed: ${res.status}`);
    return (await res.json()) as MobileConnection[];
  },

  async listImports(organizationId: string): Promise<MobileImportItem[]> {
    const headers = await authHeaders();
    const res = await fetch(`${API_BASE}/interoperability/imports?organizationId=${organizationId}`, { headers });
    if (!res.ok) throw new Error(`Imports fetch failed: ${res.status}`);
    return (await res.json()) as MobileImportItem[];
  },

  async approveImport(importId: string, approve: boolean): Promise<MobileImportItem> {
    const headers = await authHeaders();
    const res = await fetch(`${API_BASE}/interoperability/imports/${importId}/review`, {
      method: 'POST',
      headers: { ...headers, 'Content-Type': 'application/json' },
      body: JSON.stringify({ approve })
    });
    if (!res.ok) throw new Error(`Import review failed: ${res.status}`);
    return (await res.json()) as MobileImportItem;
  },

  async listIiifManifests(organizationId: string): Promise<MobileIiifManifest[]> {
    const headers = await authHeaders();
    const res = await fetch(`${API_BASE}/interoperability/iiif/manifests?organizationId=${organizationId}`, { headers });
    if (!res.ok) throw new Error(`IIIF manifests fetch failed: ${res.status}`);
    return (await res.json()) as MobileIiifManifest[];
  }
};
