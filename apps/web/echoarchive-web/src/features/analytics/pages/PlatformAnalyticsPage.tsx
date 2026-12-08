import { useEffect, useState } from 'react';
import { MetricCard } from '../components/MetricCard';
import { analyticsApi } from '../services/analyticsApi';
import type { AggregationJob, PlatformOverviewMetrics } from '../types/analytics';
import { formatStorageMb } from '../utils/analyticsUtils';

export function PlatformAnalyticsPage() {
  const [overview, setOverview] = useState<PlatformOverviewMetrics | null>(null);
  const [jobs, setJobs] = useState<AggregationJob[]>([]);
  const [error, setError] = useState<string | null>(null);

  async function load() {
    try {
      const [ov, ag] = await Promise.all([
        analyticsApi.getPlatformOverview(),
        analyticsApi.listAggregationJobs()
      ]);
      setOverview(ov.data);
      setJobs(ag.data);
      setError(null);
    } catch {
      setError('Platform analytics requires platform administrator permissions.');
    }
  }

  useEffect(() => {
    void load();
  }, []);

  async function trigger(periodType: 'DAILY' | 'MONTHLY') {
    await analyticsApi.runAggregation(periodType);
    await load();
  }

  return (
    <div className="max-w-6xl mx-auto px-4 py-6 space-y-6">
      <div className="flex items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Platform Operational Analytics</h1>
          <p className="text-sm text-gray-600">Cross-platform preservation health, pipeline failures, and scheduled snapshot runs.</p>
        </div>
        <div className="flex gap-2">
          <button type="button" onClick={() => void trigger('DAILY')} className="px-3 py-1.5 text-sm bg-blue-700 text-white rounded">
            Run Daily Snapshot
          </button>
          <button type="button" onClick={() => void trigger('MONTHLY')} className="px-3 py-1.5 text-sm bg-slate-800 text-white rounded">
            Run Monthly Snapshot
          </button>
        </div>
      </div>

      {error && <div className="p-3 rounded bg-red-50 border border-red-200 text-sm text-red-800">{error}</div>}

      {overview && (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          <MetricCard title="Active Organizations" value={`${overview.activeOrganizations} / ${overview.totalOrganizations}`} />
          <MetricCard title="Archive Records" value={overview.totalArchiveRecords} subtitle={`${overview.publishedArchiveRecords} published`} />
          <MetricCard title="Media Assets & Storage" value={overview.totalUploadedAssets} subtitle={formatStorageMb(overview.totalStorageBytes)} />
          <MetricCard title="AI & Search Activity" value={overview.totalSearches} subtitle={`${overview.totalAiQuestions} AI questions (${overview.aiProviderFailures} failures)`} />
        </div>
      )}

      <section className="bg-white rounded-lg border border-gray-200 p-4 shadow-sm">
        <h2 className="text-sm font-semibold text-gray-900 mb-3">Recent Aggregation Jobs</h2>
        {jobs.length === 0 ? (
          <p className="text-xs text-gray-500">No scheduled or manual aggregation jobs recorded yet.</p>
        ) : (
          <table className="w-full text-xs text-left">
            <thead>
              <tr className="border-b border-gray-200 text-gray-600">
                <th className="py-1.5">Type</th>
                <th className="py-1.5">Period</th>
                <th className="py-1.5">Status</th>
                <th className="py-1.5 text-right">Snapshots Written</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {jobs.map((j) => (
                <tr key={j.id}>
                  <td className="py-1.5 font-medium">{j.jobType}</td>
                  <td className="py-1.5">{j.periodType}</td>
                  <td className="py-1.5">{j.status}</td>
                  <td className="py-1.5 text-right">{j.snapshotsWritten}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </div>
  );
}
