import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { IiifViewer } from '../components/IiifViewer';
import { interoperabilityApi } from '../services/interoperabilityApi';
import type { ExportFormat, IiifManifestRecord } from '../types/interoperability';

export const ExportsAndIiifPage: React.FC = () => {
  const [orgId, setOrgId] = useState('');
  const [format, setFormat] = useState<ExportFormat>('JSON_LD');
  const [publicOnly, setPublicOnly] = useState(true);
  const [exportOutput, setExportOutput] = useState<string | null>(null);
  const [manifestUrl, setManifestUrl] = useState('');
  const [allowLocalMock, setAllowLocalMock] = useState(false);
  const [manifest, setManifest] = useState<IiifManifestRecord | null>(null);
  const [error, setError] = useState<string | null>(null);

  async function handleExport(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    try {
      const job = await interoperabilityApi.createExport({ organizationId: orgId.trim(), format, publicOnly });
      const textRes = await interoperabilityApi.downloadExportText(job.data.id);
      setExportOutput(typeof textRes.data === 'string' ? textRes.data : JSON.stringify(textRes.data, null, 2));
    } catch {
      setError('Failed to generate or download authorized metadata export.');
    }
  }

  async function handleValidateIiif(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    try {
      const res = await interoperabilityApi.validateIiifManifest({
        organizationId: orgId.trim(),
        manifestUrl: manifestUrl.trim(),
        allowLocalMock
      });
      setManifest(res.data);
    } catch {
      setError('IIIF manifest validation failed (check URL security policy and manifest JSON).');
    }
  }

  return (
    <div className="min-h-screen bg-slate-50 py-8">
      <div className="max-w-7xl mx-auto px-4 space-y-6">
        <div className="flex items-center justify-between">
          <h1 className="text-2xl font-bold text-slate-900">Metadata Exports & External IIIF Viewer</h1>
          <Link to="/integrations" className="text-sm text-indigo-700 hover:underline">
            ← Back to Integrations
          </Link>
        </div>

        {error && <div className="p-3 bg-red-50 text-red-700 rounded text-sm">{error}</div>}

        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <form onSubmit={handleExport} className="bg-white p-5 rounded-xl border border-slate-200 space-y-3">
            <h2 className="font-semibold text-slate-900">Export Authorized Archive Metadata</h2>
            <input
              type="text"
              value={orgId}
              onChange={(e) => setOrgId(e.target.value)}
              placeholder="Organization UUID..."
              className="w-full px-3 py-2 border border-slate-300 rounded text-sm font-mono"
            />
            <div className="flex items-center gap-3">
              <select
                value={format}
                onChange={(e) => setFormat(e.target.value as ExportFormat)}
                className="px-3 py-2 border border-slate-300 rounded text-sm"
              >
                <option value="JSON_LD">JSON-LD</option>
                <option value="DUBLIN_CORE_XML">Dublin Core XML</option>
                <option value="JSON">JSON</option>
                <option value="CSV">CSV (Formula-safe)</option>
              </select>
              <label className="flex items-center gap-2 text-xs text-slate-700">
                <input type="checkbox" checked={publicOnly} onChange={(e) => setPublicOnly(e.target.checked)} />
                Public records only
              </label>
            </div>
            <button type="submit" className="px-4 py-2 bg-indigo-600 text-white text-sm rounded font-medium">
              Generate & Preview Export
            </button>
          </form>

          <form onSubmit={handleValidateIiif} className="bg-white p-5 rounded-xl border border-slate-200 space-y-3">
            <h2 className="font-semibold text-slate-900">Load External IIIF Presentation Manifest</h2>
            <input
              type="url"
              value={manifestUrl}
              onChange={(e) => setManifestUrl(e.target.value)}
              placeholder="https://museum.example/iiif/manifest.json"
              className="w-full px-3 py-2 border border-slate-300 rounded text-sm"
            />
            <label className="flex items-center gap-2 text-xs text-slate-700">
              <input type="checkbox" checked={allowLocalMock} onChange={(e) => setAllowLocalMock(e.target.checked)} />
              Allow local test manifest server
            </label>
            <button type="submit" className="px-4 py-2 bg-slate-900 text-white text-sm rounded font-medium">
              Validate & View Canvases
            </button>
          </form>
        </div>

        {manifest && <IiifViewer manifest={manifest} />}

        {exportOutput && (
          <pre className="p-4 bg-slate-900 text-slate-100 rounded-xl text-xs overflow-auto max-h-[380px]">
            {exportOutput}
          </pre>
        )}
      </div>
    </div>
  );
};
