import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { interoperabilityApi } from '../services/interoperabilityApi';
import type { ExternalMetadataRecord, ImportJob, IntegrationConnection } from '../types/interoperability';
import { formatImportStatusLabel } from '../utils/interoperabilityUtils';

export const ImportReviewAndSyncPage: React.FC = () => {
  const [connections, setConnections] = useState<IntegrationConnection[]>([]);
  const [selectedConnectionId, setSelectedConnectionId] = useState('');
  const [selectedOrgId, setSelectedOrgId] = useState('');
  const [externalRecords, setExternalRecords] = useState<ExternalMetadataRecord[]>([]);
  const [imports, setImports] = useState<ImportJob[]>([]);
  const [message, setMessage] = useState<string | null>(null);

  useEffect(() => {
    interoperabilityApi
      .listConnections()
      .then((res) => {
        setConnections(res.data);
        if (res.data[0]) {
          setSelectedConnectionId(res.data[0].id);
          setSelectedOrgId(res.data[0].organizationId);
        }
      })
      .catch(() => setConnections([]));
  }, []);

  useEffect(() => {
    if (!selectedConnectionId) return;
    interoperabilityApi
      .listExternalRecords(selectedConnectionId)
      .then((res) => setExternalRecords(res.data))
      .catch(() => setExternalRecords([]));
  }, [selectedConnectionId]);

  useEffect(() => {
    if (!selectedOrgId) return;
    interoperabilityApi
      .listImports(selectedOrgId)
      .then((res) => setImports(res.data))
      .catch(() => setImports([]));
  }, [selectedOrgId]);

  async function handleQueue(extId: string) {
    const res = await interoperabilityApi.queueImport(extId);
    setImports((prev) => [res.data, ...prev]);
    setMessage('External record queued for human import review.');
  }

  async function handleReview(importId: string, approve: boolean) {
    const res = await interoperabilityApi.reviewImport(importId, approve);
    setImports((prev) => prev.map((j) => (j.id === importId ? res.data : j)));
    setMessage(approve ? 'Approved into Draft archive record.' : 'Import proposal rejected.');
  }

  return (
    <div className="min-h-screen bg-slate-50 py-8">
      <div className="max-w-7xl mx-auto px-4 space-y-6">
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Import Preview & Review</h1>
            <p className="text-sm text-slate-600">
              Inspect mapped fields, unknown preserved source tags, and duplicates before creating Draft archive records.
            </p>
          </div>
          <Link to="/integrations" className="text-sm text-indigo-700 hover:underline">
            ← Back to Integrations
          </Link>
        </div>

        {message && <div className="p-3 bg-blue-50 text-blue-800 rounded text-sm">{message}</div>}

        <div className="bg-white p-4 rounded-xl border border-slate-200 flex items-center gap-3">
          <label className="text-sm font-medium">Connection:</label>
          <select
            value={selectedConnectionId}
            onChange={(e) => {
              const id = e.target.value;
              setSelectedConnectionId(id);
              const conn = connections.find((c) => c.id === id);
              if (conn) setSelectedOrgId(conn.organizationId);
            }}
            className="border border-slate-300 rounded px-3 py-1.5 text-sm"
          >
            {connections.map((c) => (
              <option key={c.id} value={c.id}>
                {c.connectionName} ({c.protocol})
              </option>
            ))}
          </select>
        </div>

        <section className="bg-white p-5 rounded-xl border border-slate-200 space-y-3">
          <h2 className="text-lg font-semibold">Discovered External Records ({externalRecords.length})</h2>
          {externalRecords.map((rec) => (
            <div key={rec.id} className="p-3 border border-slate-200 rounded-lg space-y-2">
              <div className="flex justify-between items-center">
                <span className="font-semibold text-sm">
                  {String(rec.normalizedMetadata.title || rec.externalIdentifier)}
                </span>
                <button
                  type="button"
                  onClick={() => handleQueue(rec.id)}
                  className="text-xs px-3 py-1 bg-indigo-600 text-white rounded"
                >
                  Queue Import Review
                </button>
              </div>
              <div className="text-xs text-slate-600">
                ID: {rec.externalIdentifier} · Status: {rec.recordStatus} · Preserved unknown keys:{' '}
                {Object.keys(rec.unknownFields || {}).length}
              </div>
              {rec.validationWarnings.length > 0 && (
                <div className="text-xs text-amber-800 bg-amber-50 p-2 rounded">
                  Warnings: {rec.validationWarnings.join(' | ')}
                </div>
              )}
            </div>
          ))}
        </section>

        <section className="bg-white p-5 rounded-xl border border-slate-200 space-y-3">
          <h2 className="text-lg font-semibold">Import Review Queue ({imports.length})</h2>
          {imports.map((job) => (
            <div key={job.id} className="p-3 border border-slate-200 rounded-lg flex flex-wrap justify-between items-center gap-2">
              <div>
                <div className="font-medium text-sm">{String(job.proposedPayload.title || job.id)}</div>
                <div className="text-xs text-slate-500">
                  {formatImportStatusLabel(job.status, job.duplicateDetected)}
                </div>
              </div>
              {job.status === 'PENDING_REVIEW' && (
                <div className="flex gap-2">
                  <button
                    type="button"
                    onClick={() => handleReview(job.id, true)}
                    className="text-xs px-3 py-1 bg-emerald-600 text-white rounded"
                  >
                    Approve to Draft
                  </button>
                  <button
                    type="button"
                    onClick={() => handleReview(job.id, false)}
                    className="text-xs px-3 py-1 bg-red-600 text-white rounded"
                  >
                    Reject
                  </button>
                </div>
              )}
            </div>
          ))}
        </section>
      </div>
    </div>
  );
};
