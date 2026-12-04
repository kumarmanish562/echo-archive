import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, RefreshCw, CheckCircle2 } from 'lucide-react';
import { searchApi } from '../services/searchApi';
import type { IndexVersion, IndexingJob } from '../types/search';

export function SearchAdminPage() {
  const [versions, setVersions] = useState<IndexVersion[]>([]);
  const [jobs, setJobs] = useState<IndexingJob[]>([]);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function refresh() {
    setLoading(true);
    setError(null);
    try {
      const [v, j] = await Promise.all([searchApi.listIndexVersions(), searchApi.listJobs()]);
      setVersions(v);
      setJobs(j);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Admin access required to manage search indexes.');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void refresh();
  }, []);

  async function handleReindex() {
    setBusy(true);
    setError(null);
    try {
      await searchApi.triggerReindex({ autoActivate: true, forceReembed: false });
      await refresh();
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to trigger re-indexing.');
    } finally {
      setBusy(false);
    }
  }

  async function handleActivate(versionId: string) {
    setBusy(true);
    setError(null);
    try {
      await searchApi.activateIndexVersion(versionId);
      await refresh();
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to activate index version.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="min-h-screen bg-gray-50 py-8">
      <div className="max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 space-y-6">
        <div className="flex items-center justify-between">
          <div>
            <Link to="/search" className="inline-flex items-center gap-1.5 text-sm text-blue-600 hover:text-blue-800 mb-2">
              <ArrowLeft className="h-4 w-4" />
              Back to search
            </Link>
            <h1 className="text-2xl font-bold text-gray-900">Search Index Administration</h1>
          </div>
          <button
            type="button"
            disabled={busy}
            onClick={handleReindex}
            className="inline-flex items-center gap-2 px-4 py-2 bg-blue-600 text-white text-sm font-medium rounded-md hover:bg-blue-700 disabled:opacity-50"
          >
            <RefreshCw className="h-4 w-4" />
            Trigger Full Re-Index
          </button>
        </div>

        {error && (
          <div className="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-800">
            {error}
          </div>
        )}

        {loading ? (
          <p className="text-sm text-gray-600">Loading index versions and jobs...</p>
        ) : (
          <>
            <section className="bg-white rounded-lg border border-gray-200 shadow-sm p-5">
              <h2 className="text-lg font-semibold text-gray-900 mb-3">Index Versions</h2>
              <div className="overflow-x-auto">
                <table className="min-w-full text-sm text-left">
                  <thead className="border-b border-gray-200 text-gray-500">
                    <tr>
                      <th className="py-2 pr-4">Version</th>
                      <th className="py-2 pr-4">Status</th>
                      <th className="py-2 pr-4">Embedding Model</th>
                      <th className="py-2 pr-4">Dim</th>
                      <th className="py-2 pr-4">Docs / Chunks</th>
                      <th className="py-2">Action</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100">
                    {versions.map((v) => (
                      <tr key={v.id}>
                        <td className="py-2 pr-4 font-medium">v{v.versionNumber}</td>
                        <td className="py-2 pr-4">{v.status}</td>
                        <td className="py-2 pr-4">{v.embeddingProvider}:{v.embeddingModel}@{v.embeddingModelVersion}</td>
                        <td className="py-2 pr-4">{v.embeddingDimension}</td>
                        <td className="py-2 pr-4">{v.documentCount} / {v.chunkCount}</td>
                        <td className="py-2">
                          {v.status === 'VALIDATED' && (
                            <button
                              type="button"
                              onClick={() => handleActivate(v.id)}
                              className="inline-flex items-center gap-1 px-2.5 py-1 rounded bg-emerald-600 text-white text-xs"
                            >
                              <CheckCircle2 className="h-3.5 w-3.5" />
                              Activate
                            </button>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </section>

            <section className="bg-white rounded-lg border border-gray-200 shadow-sm p-5">
              <h2 className="text-lg font-semibold text-gray-900 mb-3">Recent Indexing Jobs</h2>
              <div className="overflow-x-auto">
                <table className="min-w-full text-sm text-left">
                  <thead className="border-b border-gray-200 text-gray-500">
                    <tr>
                      <th className="py-2 pr-4">Type</th>
                      <th className="py-2 pr-4">Status</th>
                      <th className="py-2 pr-4">Processed / Skipped / Failed</th>
                      <th className="py-2 pr-4">Attempts</th>
                      <th className="py-2">Error</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100">
                    {jobs.map((j) => (
                      <tr key={j.id}>
                        <td className="py-2 pr-4 font-medium">{j.jobType}</td>
                        <td className="py-2 pr-4">{j.status}</td>
                        <td className="py-2 pr-4">{j.processedDocuments} / {j.skippedDocuments} / {j.failedDocuments}</td>
                        <td className="py-2 pr-4">{j.attemptCount}</td>
                        <td className="py-2 text-xs text-red-600">{j.errorMessage || '-'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </section>
          </>
        )}
      </div>
    </div>
  );
}
