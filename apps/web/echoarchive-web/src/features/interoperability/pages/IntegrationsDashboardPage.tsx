import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { interoperabilityApi } from '../services/interoperabilityApi';
import type {
  Institution,
  IntegrationAuditEntry,
  IntegrationConnection,
  RepositoryProtocol
} from '../types/interoperability';
import { formatConnectionHealthBadge, validateExternalEndpointUrl } from '../utils/interoperabilityUtils';

export const IntegrationsDashboardPage: React.FC = () => {
  const [institutions, setInstitutions] = useState<Institution[]>([]);
  const [connections, setConnections] = useState<IntegrationConnection[]>([]);
  const [auditLogs, setAuditLogs] = useState<IntegrationAuditEntry[]>([]);
  const [selectedOrgId, setSelectedOrgId] = useState('');
  const [selectedInstId, setSelectedInstId] = useState('');
  const [instName, setInstName] = useState('');
  const [connName, setConnName] = useState('');
  const [protocol, setProtocol] = useState<RepositoryProtocol>('OAI_PMH');
  const [baseUrl, setBaseUrl] = useState('');
  const [allowLocalMock, setAllowLocalMock] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    Promise.all([interoperabilityApi.listInstitutions(), interoperabilityApi.listConnections()])
      .then(([instRes, connRes]) => {
        setInstitutions(instRes.data);
        setConnections(connRes.data);
        if (instRes.data[0]) {
          setSelectedOrgId(instRes.data[0].organizationId);
          setSelectedInstId(instRes.data[0].id);
        }
      })
      .catch(() => setError('Failed to load institutional integrations.'));
  }, []);

  useEffect(() => {
    if (!selectedOrgId) return;
    interoperabilityApi
      .listAuditLogs(selectedOrgId)
      .then((res) => setAuditLogs(res.data))
      .catch(() => setAuditLogs([]));
  }, [selectedOrgId]);

  async function handleRegisterInstitution(e: React.FormEvent) {
    e.preventDefault();
    if (!selectedOrgId.trim() || !instName.trim()) return;
    setError(null);
    try {
      const res = await interoperabilityApi.createInstitution({
        organizationId: selectedOrgId.trim(),
        name: instName.trim(),
        institutionType: 'MUSEUM',
        publicVisible: true
      });
      setInstitutions((prev) => [res.data, ...prev]);
      setSelectedInstId(res.data.id);
      setInstName('');
      setMessage(`Registered institutional workspace "${res.data.name}".`);
    } catch {
      setError('Could not register institution (check organization UUID and permissions).');
    }
  }

  async function handleRegisterConnection(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    const urlError = validateExternalEndpointUrl(baseUrl, allowLocalMock);
    if (urlError) {
      setError(urlError);
      return;
    }
    try {
      const res = await interoperabilityApi.registerConnection({
        institutionId: selectedInstId,
        organizationId: selectedOrgId,
        connectionName: connName.trim(),
        protocol,
        baseUrl: baseUrl.trim(),
        authenticationType: 'NONE',
        metadataFormat: protocol === 'OAI_PMH' ? 'oai_dc' : 'json_ld',
        defaultLanguage: 'en',
        allowLocalMock,
        syncFrequency: 'DAILY'
      });
      setConnections((prev) => [res.data, ...prev]);
      setConnName('');
      setBaseUrl('');
      setMessage(`Registered connection "${res.data.connectionName}".`);
    } catch {
      setError('Repository connection rejected (verify SSRF policy or organization permissions).');
    }
  }

  async function handleTest(connectionId: string) {
    setError(null);
    try {
      const res = await interoperabilityApi.testConnection(connectionId);
      setMessage(`Connection test: ${res.data.healthStatus} (${res.data.message})`);
    } catch {
      setError('Connectivity check failed.');
    }
  }

  async function handleHarvest(connectionId: string) {
    setError(null);
    try {
      const res = await interoperabilityApi.startHarvest(connectionId);
      setMessage(
        `Harvest finished (${res.data.status}): discovered ${res.data.discoveredCount}, processed ${res.data.processedCount}.`
      );
    } catch {
      setError('Harvest execution failed.');
    }
  }

  return (
    <div className="min-h-screen bg-slate-50 py-8">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 space-y-6">
        <header className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Institutional Interoperability</h1>
            <p className="text-sm text-slate-600">
              Manage partner institutions, OAI-PMH & IIIF connections, harvesting, and synchronization.
            </p>
          </div>
          <nav className="flex flex-wrap gap-2 text-sm">
            <Link to="/integrations/imports" className="px-3 py-1.5 rounded bg-indigo-600 text-white font-medium">
              Import Review
            </Link>
            <Link to="/integrations/exports" className="px-3 py-1.5 rounded bg-white border border-slate-300 text-slate-700">
              Exports & IIIF Viewer
            </Link>
          </nav>
        </header>

        {error && <div className="p-3 bg-red-50 text-red-700 rounded text-sm">{error}</div>}
        {message && <div className="p-3 bg-blue-50 text-blue-800 rounded text-sm">{message}</div>}

        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <form onSubmit={handleRegisterInstitution} className="bg-white p-5 rounded-xl border border-slate-200 space-y-3">
            <h2 className="font-semibold text-slate-900">Register Institutional Profile</h2>
            <input
              type="text"
              value={selectedOrgId}
              onChange={(e) => setSelectedOrgId(e.target.value)}
              placeholder="Organization UUID..."
              className="w-full px-3 py-2 border border-slate-300 rounded text-sm font-mono"
            />
            <input
              type="text"
              value={instName}
              onChange={(e) => setInstName(e.target.value)}
              placeholder="Institution name (e.g., University Manuscripts Library)..."
              className="w-full px-3 py-2 border border-slate-300 rounded text-sm"
            />
            <button type="submit" className="px-4 py-2 bg-slate-900 text-white text-sm rounded">
              Save Institution
            </button>
          </form>

          <form onSubmit={handleRegisterConnection} className="bg-white p-5 rounded-xl border border-slate-200 space-y-3">
            <h2 className="font-semibold text-slate-900">Register External Repository Connection</h2>
            <div className="grid grid-cols-2 gap-2">
              <input
                type="text"
                value={connName}
                onChange={(e) => setConnName(e.target.value)}
                placeholder="Connection label..."
                className="px-3 py-2 border border-slate-300 rounded text-sm"
              />
              <select
                value={protocol}
                onChange={(e) => setProtocol(e.target.value as RepositoryProtocol)}
                className="px-3 py-2 border border-slate-300 rounded text-sm"
              >
                <option value="OAI_PMH">OAI-PMH</option>
                <option value="IIIF">IIIF</option>
                <option value="JSON_LD">JSON-LD</option>
                <option value="REST_API">REST API</option>
              </select>
            </div>
            <input
              type="url"
              value={baseUrl}
              onChange={(e) => setBaseUrl(e.target.value)}
              placeholder="https://repository.example.edu/oai"
              className="w-full px-3 py-2 border border-slate-300 rounded text-sm"
            />
            <label className="flex items-center gap-2 text-xs text-slate-700">
              <input
                type="checkbox"
                checked={allowLocalMock}
                onChange={(e) => setAllowLocalMock(e.target.checked)}
              />
              Allow explicit local development mock endpoint (requires server flag)
            </label>
            <button type="submit" className="px-4 py-2 bg-indigo-600 text-white text-sm rounded font-medium">
              Add Connection
            </button>
          </form>
        </div>

        <section className="bg-white p-5 rounded-xl border border-slate-200 space-y-3">
          <h2 className="text-lg font-semibold text-slate-900">Configured Repository Connections</h2>
          {connections.length === 0 ? (
            <p className="text-sm text-slate-500">No external repository connections configured yet.</p>
          ) : (
            <div className="space-y-2">
              {connections.map((conn) => (
                <div key={conn.id} className="p-3 border border-slate-200 rounded-lg flex flex-wrap items-center justify-between gap-3">
                  <div>
                    <div className="font-semibold text-slate-900">{conn.connectionName}</div>
                    <div className="text-xs text-slate-500 font-mono">
                      {conn.protocol} · {conn.baseUrl} · {formatConnectionHealthBadge(conn.healthStatus)}
                    </div>
                  </div>
                  <div className="flex gap-2">
                    <button
                      type="button"
                      onClick={() => handleTest(conn.id)}
                      className="text-xs px-3 py-1.5 border border-slate-300 rounded hover:bg-slate-50"
                    >
                      Test Connection
                    </button>
                    <button
                      type="button"
                      onClick={() => handleHarvest(conn.id)}
                      className="text-xs px-3 py-1.5 bg-emerald-600 text-white rounded hover:bg-emerald-700"
                    >
                      Run Harvest
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>

        <section className="bg-white p-5 rounded-xl border border-slate-200 space-y-2">
          <h2 className="text-base font-semibold text-slate-900">Integration Audit Trail</h2>
          {auditLogs.length === 0 ? (
            <p className="text-sm text-slate-500">No audit events recorded for current organization filter.</p>
          ) : (
            <ul className="divide-y divide-slate-100 text-xs">
              {auditLogs.slice(0, 15).map((entry) => (
                <li key={entry.id} className="py-2 flex justify-between">
                  <span className="font-mono text-slate-800">{entry.action} ({entry.targetType})</span>
                  <span className="text-slate-500">{entry.createdAt}</span>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>
    </div>
  );
};
