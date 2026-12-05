import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Activity, ArrowLeft, PlayCircle, ShieldCheck } from 'lucide-react';
import { aiApi } from '../services/aiApi';
import type { AiEvaluationRun, AiHealthStatus, AiMetrics } from '../types/ai';

export function AiAdminPage() {
  const [health, setHealth] = useState<AiHealthStatus | null>(null);
  const [metrics, setMetrics] = useState<AiMetrics | null>(null);
  const [config, setConfig] = useState<Record<string, unknown> | null>(null);
  const [evaluations, setEvaluations] = useState<AiEvaluationRun[]>([]);
  const [loading, setLoading] = useState(true);
  const [runningEval, setRunningEval] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function loadAll() {
    setLoading(true);
    setError(null);
    try {
      const [h, m, c, e] = await Promise.all([
        aiApi.getAdminHealth(),
        aiApi.getAdminMetrics(),
        aiApi.getAdminConfig(),
        aiApi.listEvaluations(),
      ]);
      setHealth(h);
      setMetrics(m);
      setConfig(c);
      setEvaluations(e);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Admin authorization required');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void loadAll();
  }, []);

  async function handleRunEvaluation() {
    setRunningEval(true);
    setError(null);
    try {
      await aiApi.runEvaluation();
      await loadAll();
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Evaluation run failed');
    } finally {
      setRunningEval(false);
    }
  }

  return (
    <div className="min-h-screen bg-gray-50 p-6">
      <div className="max-w-5xl mx-auto space-y-6">
        <div className="flex items-center justify-between">
          <Link to="/ai" className="inline-flex items-center gap-1.5 text-sm text-blue-600 hover:underline">
            <ArrowLeft className="h-4 w-4" />
            Back to AI Discovery
          </Link>
          <button
            type="button"
            disabled={runningEval}
            onClick={() => void handleRunEvaluation()}
            className="inline-flex items-center gap-2 px-4 py-2 bg-blue-600 text-white rounded-md text-sm font-medium hover:bg-blue-700 disabled:opacity-50"
          >
            <PlayCircle className="h-4 w-4" />
            {runningEval ? 'Running Benchmark...' : 'Run Groundedness Evaluation'}
          </button>
        </div>

        <h1 className="text-2xl font-bold text-gray-900">AI Discovery Operations & Governance</h1>

        {error && (
          <div className="rounded-md bg-red-50 border border-red-200 p-4 text-sm text-red-800">{error}</div>
        )}

        {loading ? (
          <div className="bg-white rounded-lg border p-8 text-center text-sm text-gray-500">Loading AI telemetry...</div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <section className="bg-white rounded-lg border border-gray-200 p-5 space-y-2">
              <h2 className="font-semibold text-gray-900 flex items-center gap-2">
                <Activity className="h-4 w-4 text-blue-600" />
                Provider Availability & Safe Config
              </h2>
              {health && (
                <div className="text-xs space-y-1 text-gray-700">
                  <div>Active Provider: <span className="font-mono font-semibold">{health.activeProvider}</span></div>
                  <div>Model: <span className="font-mono">{health.modelName}</span></div>
                  <div>Status: <span className="font-semibold">{health.enabled ? 'ENABLED' : 'DISABLED'}</span></div>
                </div>
              )}
              {config && (
                <div className="pt-2 text-xs text-gray-600 space-y-1 border-t">
                  <div>Prompt Version: <span className="font-mono">{String(config.promptVersion)}</span></div>
                  <div>Max Evidence Items: {String(config.maxEvidenceItems)}</div>
                  <div>Citation Validation: {String(config.citationValidationEnabled)}</div>
                </div>
              )}
            </section>

            <section className="bg-white rounded-lg border border-gray-200 p-5 space-y-2">
              <h2 className="font-semibold text-gray-900 flex items-center gap-2">
                <ShieldCheck className="h-4 w-4 text-emerald-600" />
                Operational Request Metrics
              </h2>
              {metrics && (
                <dl className="grid grid-cols-2 gap-2 text-xs text-gray-700">
                  <div>Total Requests: <strong className="text-gray-900">{metrics.totalRequests ?? 0}</strong></div>
                  <div>Failed Requests: <strong className="text-gray-900">{metrics.failedRequests ?? 0}</strong></div>
                  <div>Abstentions: <strong className="text-gray-900">{metrics.insufficientEvidenceCount ?? 0}</strong></div>
                  <div>Avg Retrieval (ms): <strong>{Math.round(metrics.avgRetrievalDurationMs ?? 0)}</strong></div>
                  <div>Avg Generation (ms): <strong>{Math.round(metrics.avgGenerationDurationMs ?? 0)}</strong></div>
                  <div>Avg Validation (ms): <strong>{Math.round(metrics.avgValidationDurationMs ?? 0)}</strong></div>
                </dl>
              )}
            </section>
          </div>
        )}

        <section className="bg-white rounded-lg border border-gray-200 p-5 space-y-3">
          <h2 className="font-semibold text-gray-900">Evaluation Runs</h2>
          {evaluations.length === 0 ? (
            <p className="text-xs text-gray-500">No persisted evaluation runs yet.</p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-xs text-left">
                <thead>
                  <tr className="border-b text-gray-500">
                    <th className="py-2 pr-3">Dataset</th>
                    <th className="py-2 pr-3">Provider / Model</th>
                    <th className="py-2 pr-3">Groundedness</th>
                    <th className="py-2 pr-3">Citation Precision</th>
                    <th className="py-2 pr-3">Abstention</th>
                    <th className="py-2">Permission Leaks</th>
                  </tr>
                </thead>
                <tbody>
                  {evaluations.map((ev) => (
                    <tr key={ev.id} className="border-b last:border-none">
                      <td className="py-2 pr-3 font-mono">{ev.datasetVersion}</td>
                      <td className="py-2 pr-3">{ev.provider} ({ev.modelName})</td>
                      <td className="py-2 pr-3">{(ev.groundednessScore * 100).toFixed(1)}%</td>
                      <td className="py-2 pr-3">{(ev.citationPrecision * 100).toFixed(1)}%</td>
                      <td className="py-2 pr-3">{(ev.abstentionAccuracy * 100).toFixed(1)}%</td>
                      <td className="py-2 font-semibold text-emerald-700">{ev.permissionLeakageCount}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
