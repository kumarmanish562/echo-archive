import { useEffect, useState } from 'react';
import { ChartCard } from '../components/ChartCard';
import { MetricCard } from '../components/MetricCard';
import { analyticsApi } from '../services/analyticsApi';
import type { OrganizationOverviewMetrics, PublicOverviewMetrics, ReportJob } from '../types/analytics';
import { formatMetricRate } from '../utils/analyticsUtils';

export function AnalyticsDashboardPage() {
  const [organizationId, setOrganizationId] = useState('');
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [orgData, setOrgData] = useState<OrganizationOverviewMetrics | null>(null);
  const [publicData, setPublicData] = useState<PublicOverviewMetrics | null>(null);
  const [reports, setReports] = useState<ReportJob[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    setLoading(true);
    analyticsApi
      .getPublicOverview(from || undefined, to || undefined)
      .then((res) => setPublicData(res.data))
      .catch(() => setError('Unable to load public preservation metrics.'))
      .finally(() => setLoading(false));
  }, [from, to]);

  async function loadOrgDashboard() {
    if (!organizationId.trim()) return;
    setLoading(true);
    setError(null);
    try {
      const [ov, rep] = await Promise.all([
        analyticsApi.getOrganizationOverview({ organizationId: organizationId.trim(), from: from || undefined, to: to || undefined }),
        analyticsApi.listReports(organizationId.trim())
      ]);
      setOrgData(ov.data);
      setReports(rep.data);
    } catch {
      setError('Unable to load organization analytics. Verify organization ID and analytics permissions.');
    } finally {
      setLoading(false);
    }
  }

  async function handleExport(format: 'CSV' | 'PDF') {
    const scope = orgData ? 'ORGANIZATION' : 'PUBLIC';
    const created = await analyticsApi.createReport({
      scope,
      organizationId: orgData?.organizationId,
      template: scope === 'ORGANIZATION' ? 'ORGANIZATION_MONTHLY' : 'COLLECTION_PRESERVATION',
      format,
      from: from || undefined,
      to: to || undefined
    });
    setReports([created.data, ...reports]);
    const blobRes = await analyticsApi.downloadReportBlob(created.data.id);
    const url = URL.createObjectURL(blobRes.data);
    const a = document.createElement('a');
    a.href = url;
    a.download = `echoarchive-report.${format.toLowerCase()}`;
    a.click();
    URL.revokeObjectURL(url);
  }

  return (
    <div className="max-w-7xl mx-auto px-4 py-6 space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Analytics, Insights & Impact Measurement</h1>
          <p className="text-sm text-gray-600">
            Preservation progress, dialect & regional coverage, community participation, and discovery quality.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => void handleExport('CSV')}
            className="px-3 py-1.5 text-sm bg-emerald-700 text-white rounded hover:bg-emerald-800"
          >
            Export CSV
          </button>
          <button
            type="button"
            onClick={() => void handleExport('PDF')}
            className="px-3 py-1.5 text-sm bg-blue-700 text-white rounded hover:bg-blue-800"
          >
            Export PDF
          </button>
        </div>
      </div>

      <div className="bg-white rounded-lg border border-gray-200 p-4 flex flex-wrap items-end gap-3 shadow-sm">
        <div className="flex-1 min-w-[240px]">
          <label htmlFor="org-id-input" className="block text-xs font-semibold text-gray-700 uppercase">Organization ID (optional)</label>
          <input
            id="org-id-input"
            type="text"
            value={organizationId}
            onChange={(e) => setOrganizationId(e.target.value)}
            placeholder="Paste Organization UUID for steward analytics..."
            className="mt-1 w-full px-3 py-1.5 text-sm border border-gray-300 rounded"
          />
        </div>
        <div>
          <label htmlFor="an-from" className="block text-xs font-semibold text-gray-700 uppercase">From</label>
          <input id="an-from" type="date" value={from} onChange={(e) => setFrom(e.target.value)} className="mt-1 px-2.5 py-1.5 text-sm border border-gray-300 rounded" />
        </div>
        <div>
          <label htmlFor="an-to" className="block text-xs font-semibold text-gray-700 uppercase">To</label>
          <input id="an-to" type="date" value={to} onChange={(e) => setTo(e.target.value)} className="mt-1 px-2.5 py-1.5 text-sm border border-gray-300 rounded" />
        </div>
        <button
          type="button"
          onClick={() => void loadOrgDashboard()}
          className="px-4 py-1.5 text-sm bg-slate-900 text-white rounded hover:bg-slate-800"
        >
          Load Organization Metrics
        </button>
      </div>

      {error && <div className="p-3 rounded bg-red-50 border border-red-200 text-sm text-red-800">{error}</div>}
      {loading && <div className="text-xs text-gray-500">Loading authorized metrics...</div>}

      {orgData ? (
        <div className="space-y-6">
          <div className="text-xs text-gray-500">
            Last updated: {orgData.generatedAt} • Timezone: {orgData.period.timezone}
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <MetricCard
              title="Archive Records"
              value={orgData.archive.totalRecords}
              subtitle={`${orgData.archive.publishedRecords} published (${formatMetricRate(orgData.archive.publicationRate)})`}
              definition="Active non-deleted records across collections."
            />
            <MetricCard
              title="Media Processing"
              value={formatMetricRate(orgData.media.processingSuccessRate)}
              subtitle={`${orgData.media.humanApprovedResults} human-reviewed vs ${orgData.media.completedJobs} machine-completed`}
              definition="Processing completion and human approval tracked separately."
            />
            <MetricCard
              title="Languages & Dialects"
              value={`${orgData.languages.distinctLanguages} / ${orgData.languages.distinctDialects}`}
              subtitle={`Translation coverage: ${formatMetricRate(orgData.languages.translationCoverageRate)}`}
              definition="Original languages and distinct dialects preserved without merging."
            />
            <MetricCard
              title="Community Impact"
              value={orgData.community.approvedContributions}
              subtitle={`Approval rate: ${formatMetricRate(orgData.community.contributionApprovalRate)}`}
              definition="Pending items excluded from approval denominator."
            />
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <ChartCard
              title="Archive Category Breakdown"
              items={orgData.archive.byCategory}
            />
            <ChartCard
              title="Language Coverage"
              items={orgData.languages.byLanguage}
            />
            <ChartCard
              title="Documented Regional Coverage"
              subtitle={orgData.geography.coverageDisclaimer}
              items={orgData.geography.documentedCoverageByRegion}
            />
            <ChartCard
              title="Historical Date Precision"
              subtitle="Approximate and unknown dates are never fabricated into exact years."
              items={orgData.history.byDatePrecision}
            />
          </div>
        </div>
      ) : publicData && (
        <div className="space-y-6">
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <MetricCard title="Public Records" value={publicData.publicPublishedRecords} definition="Published public heritage records" />
            <MetricCard title="Public Collections" value={publicData.publicCollections} />
            <MetricCard title="Documented Languages" value={publicData.documentedLanguages} />
            <MetricCard title="Documented Regions" value={publicData.documentedRegions} />
          </div>
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <ChartCard title="Public Categories" items={publicData.byCategory} />
            <ChartCard title="Public Languages" items={publicData.byLanguage} />
            <ChartCard title="Public Geographic Coverage" subtitle="Small groups suppressed for cultural privacy." items={publicData.byRegion} />
            <ChartCard title="Public Historical Periods" items={publicData.byPeriod} />
          </div>
        </div>
      )}
    </div>
  );
}
