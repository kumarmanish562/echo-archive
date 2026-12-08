import type { MobileContributorStats, MobilePublicAnalytics } from '../types/analytics';

const API_BASE = process.env.EXPO_PUBLIC_API_URL || 'http://localhost:8080/api/v1';

export const analyticsMobileService = {
  async getPublicOverview(token: string) {
    const res = await fetch(`${API_BASE}/analytics/public/overview`, {
      headers: { Authorization: `Bearer ${token}` }
    });
    if (!res.ok) throw new Error(`Public analytics failed: ${res.status}`);
    return (await res.json()) as MobilePublicAnalytics;
  },

  async getMyContributorStats(token: string) {
    const res = await fetch(`${API_BASE}/analytics/contributors/me`, {
      headers: { Authorization: `Bearer ${token}` }
    });
    if (!res.ok) throw new Error(`Contributor stats failed: ${res.status}`);
    return (await res.json()) as MobileContributorStats;
  }
};
