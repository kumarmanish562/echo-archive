import { api } from '../../../services/api';
import type {
  AggregationJob,
  OrganizationOverviewMetrics,
  PlatformOverviewMetrics,
  PublicOverviewMetrics,
  ReportJob
} from '../types/analytics';
import { buildOrganizationAnalyticsParams } from '../utils/analyticsUtils';

export const analyticsApi = {
  getOrganizationOverview: (params: {
    organizationId: string;
    from?: string;
    to?: string;
    collectionId?: string;
    languageCode?: string;
  }) =>
    api.get<OrganizationOverviewMetrics>('/analytics/organization/overview', {
      params: buildOrganizationAnalyticsParams(params)
    }),

  getPlatformOverview: (from?: string, to?: string) =>
    api.get<PlatformOverviewMetrics>('/analytics/platform/overview', { params: { from, to } }),

  getPublicOverview: (from?: string, to?: string) =>
    api.get<PublicOverviewMetrics>('/analytics/public/overview', { params: { from, to } }),

  listReports: (organizationId?: string) =>
    api.get<ReportJob[]>('/analytics/reports', { params: { organizationId } }),

  createReport: (payload: {
    scope: 'ORGANIZATION' | 'PLATFORM' | 'PUBLIC';
    organizationId?: string;
    template: string;
    format: 'CSV' | 'PDF';
    from?: string;
    to?: string;
  }) => api.post<ReportJob>('/analytics/reports', payload),

  downloadReportBlob: (reportId: string) =>
    api.get<Blob>(`/analytics/reports/${reportId}/download`, { responseType: 'blob' }),

  listAggregationJobs: () =>
    api.get<AggregationJob[]>('/analytics/admin/aggregations'),

  runAggregation: (periodType: 'DAILY' | 'MONTHLY') =>
    api.post<AggregationJob>('/analytics/admin/aggregations/run', { periodType })
};
