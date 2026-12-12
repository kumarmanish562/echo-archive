import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { governanceApi, type DeletionRequestDto, type UserDataExportDto } from '../services/governanceApi';
import { formatDeletionLifecycleLabel } from '../utils/privacySecurityUtils';

export const PrivacyAndGovernancePage: React.FC = () => {
  const [exportsList, setExportsList] = useState<UserDataExportDto[]>([]);
  const [deletions, setDeletions] = useState<DeletionRequestDto[]>([]);
  const [deletionReason, setDeletionReason] = useState('');
  const [notice, setNotice] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    Promise.all([governanceApi.listMyExports(), governanceApi.listMyDeletions()])
      .then(([expRes, delRes]) => {
        setExportsList(expRes.data);
        setDeletions(delRes.data);
      })
      .catch(() => setError('Unable to load privacy & lifecycle records.'));
  }, []);

  async function handleExportData() {
    setError(null);
    try {
      const res = await governanceApi.exportMyData();
      setExportsList((prev) => [res.data, ...prev]);
      setNotice('Personal data export package generated with 7-day expiry.');
    } catch {
      setError('Could not generate personal data export.');
    }
  }

  async function handleDeletionSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    try {
      const res = await governanceApi.submitDeletionRequest({
        scope: 'USER_ACCOUNT',
        reason: deletionReason.trim() || 'User privacy request'
      });
      setDeletions((prev) => [res.data, ...prev]);
      setDeletionReason('');
      setNotice('Deletion request queued for governance review (institutional preservation records remain protected).');
    } catch {
      setError('Could not submit account deletion request.');
    }
  }

  return (
    <div className="min-h-screen bg-slate-50 py-8">
      <div className="max-w-5xl mx-auto px-4 space-y-6">
        <header className="flex items-center justify-between">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Privacy, Cultural Rights & Data Lifecycle</h1>
            <p className="text-sm text-slate-600">
              Export personal contribution history or request anonymization without erasing institutionally preserved heritage.
            </p>
          </div>
          <Link to="/dashboard" className="text-sm text-indigo-700 hover:underline">
            ← Dashboard
          </Link>
        </header>

        {error && <div className="p-3 bg-red-50 text-red-700 rounded text-sm">{error}</div>}
        {notice && <div className="p-3 bg-emerald-50 text-emerald-800 rounded text-sm">{notice}</div>}

        <section className="bg-white p-5 rounded-xl border border-slate-200 space-y-3">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-semibold">Personal Data Export</h2>
            <button
              type="button"
              onClick={handleExportData}
              className="px-4 py-2 bg-indigo-600 text-white text-sm rounded font-medium hover:bg-indigo-700"
            >
              Generate My Data Export
            </button>
          </div>
          {exportsList.map((exp) => (
            <div key={exp.id} className="p-3 border border-slate-200 rounded text-xs flex justify-between">
              <span className="font-mono">{exp.id} · {exp.status} ({exp.recordCount} sections)</span>
              <span className="text-slate-500">Expires: {exp.expiresAt}</span>
            </div>
          ))}
        </section>

        <section className="bg-white p-5 rounded-xl border border-slate-200 space-y-3">
          <h2 className="text-lg font-semibold">Account Deletion & Anonymization Request</h2>
          <p className="text-xs text-amber-800 bg-amber-50 p-2.5 rounded">
            Policy: Personal identifiers and drafts are anonymized or removed on approval, while institutionally owned published cultural records are preserved under archival governance.
          </p>
          <form onSubmit={handleDeletionSubmit} className="flex gap-2">
            <input
              type="text"
              value={deletionReason}
              onChange={(e) => setDeletionReason(e.target.value)}
              placeholder="Optional reason for request..."
              className="flex-1 px-3 py-2 border border-slate-300 rounded text-sm"
            />
            <button type="submit" className="px-4 py-2 bg-red-600 text-white text-sm rounded font-medium">
              Submit Request
            </button>
          </form>
          {deletions.map((req) => (
            <div key={req.id} className="p-3 border border-slate-200 rounded text-xs flex justify-between">
              <span className="font-medium">{formatDeletionLifecycleLabel(req.lifecycleStatus, req.preservedArchiveCount)}</span>
              <span className="text-slate-500">{req.createdAt}</span>
            </div>
          ))}
        </section>
      </div>
    </div>
  );
};
