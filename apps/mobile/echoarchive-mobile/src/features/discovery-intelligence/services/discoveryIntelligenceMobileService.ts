import { authService } from '../../authentication/services/authService';
import type { MobileDiscoveryHome, MobileRecommendation, MobileResearchPathway } from '../types/discoveryIntelligence';

const API_BASE = process.env.EXPO_PUBLIC_API_URL || 'http://localhost:8080/api/v1';

async function authHeaders(): Promise<Record<string, string>> {
  const token = await authService.getAccessToken();
  return token ? { Authorization: `Bearer ${token}` } : {};
}

export const discoveryIntelligenceMobileService = {
  async getHome(): Promise<MobileDiscoveryHome> {
    const headers = await authHeaders();
    const res = await fetch(`${API_BASE}/discovery-intelligence/home`, { headers });
    if (!res.ok) throw new Error(`Discovery home failed: ${res.status}`);
    return (await res.json()) as MobileDiscoveryHome;
  },

  async recommend(queryText: string, crossLanguage: boolean): Promise<MobileRecommendation[]> {
    const headers = await authHeaders();
    const res = await fetch(`${API_BASE}/discovery-intelligence/recommendations`, {
      method: 'POST',
      headers: {
        ...headers,
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({ queryText, crossLanguage, limit: 10 })
    });
    if (!res.ok) throw new Error(`Recommendation request failed: ${res.status}`);
    const data = (await res.json()) as { recommendations: MobileRecommendation[] };
    return data.recommendations || [];
  },

  async listPathways(): Promise<MobileResearchPathway[]> {
    const headers = await authHeaders();
    const res = await fetch(`${API_BASE}/discovery-intelligence/pathways`, { headers });
    if (!res.ok) throw new Error(`Pathways list failed: ${res.status}`);
    return (await res.json()) as MobileResearchPathway[];
  },

  async getPathway(pathwayId: string): Promise<MobileResearchPathway> {
    const headers = await authHeaders();
    const res = await fetch(`${API_BASE}/discovery-intelligence/pathways/${pathwayId}`, { headers });
    if (!res.ok) throw new Error(`Pathway fetch failed: ${res.status}`);
    return (await res.json()) as MobileResearchPathway;
  },

  async submitFeedback(archiveRecordId: string, feedbackType: 'RELEVANT' | 'NOT_RELEVANT') {
    const headers = await authHeaders();
    const res = await fetch(`${API_BASE}/discovery-intelligence/feedback`, {
      method: 'POST',
      headers: {
        ...headers,
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({ archiveRecordId, feedbackType })
    });
    if (!res.ok) throw new Error(`Feedback submission failed: ${res.status}`);
  }
};
