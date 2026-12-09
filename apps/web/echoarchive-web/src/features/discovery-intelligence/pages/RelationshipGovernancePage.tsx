import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { discoveryIntelligenceApi } from '../services/discoveryIntelligenceApi';
import type { KnowledgeRelationship, RankingWeights, RelationshipStatus } from '../types/discoveryIntelligence';

export const RelationshipGovernancePage: React.FC = () => {
  const [statusFilter, setStatusFilter] = useState<RelationshipStatus>('PROPOSED');
  const [items, setItems] = useState<KnowledgeRelationship[]>([]);
  const [weights, setWeights] = useState<RankingWeights | null>(null);
  const [reviewNote, setReviewNote] = useState('');
  const [message, setMessage] = useState<string | null>(null);

  useEffect(() => {
    discoveryIntelligenceApi
      .listRelationships(statusFilter)
      .then((res) => setItems(res.data))
      .catch(() => setItems([]));
  }, [statusFilter]);

  useEffect(() => {
    discoveryIntelligenceApi
      .getAdminWeights()
      .then((res) => setWeights(res.data))
      .catch(() => setWeights(null));
  }, []);

  async function handleReview(
    id: string,
    decision: 'APPROVE' | 'REQUEST_EVIDENCE' | 'REJECT' | 'MARK_CONTESTED'
  ) {
    try {
      await discoveryIntelligenceApi.reviewRelationship(id, { decision, reviewNotes: reviewNote });
      setItems((prev) => prev.filter((item) => item.id !== id));
      setMessage(`Relationship ${id.slice(0, 8)} updated with decision ${decision}.`);
    } catch {
      setMessage('Action blocked (check reviewer permissions or self-approval rules).');
    }
  }

  return (
    <div className="min-h-screen bg-slate-50 py-8">
      <div className="max-w-6xl mx-auto px-4 space-y-6">
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Relationship Governance & Ranking Weights</h1>
            <p className="text-sm text-slate-600">
              Review AI-suggested and contributor-proposed cultural connections against documentary evidence.
            </p>
          </div>
          <Link to="/discover" className="text-sm text-indigo-700 hover:underline">
            ← Back to Discovery Home
          </Link>
        </div>

        {message && <div className="p-3 bg-blue-50 text-blue-800 rounded text-sm">{message}</div>}

        {weights && (
          <section className="bg-white p-4 rounded-xl border border-slate-200">
            <h2 className="text-sm font-semibold text-slate-800 mb-2">
              Active Ranking Weights ({weights.configName})
            </h2>
            <div className="grid grid-cols-2 sm:grid-cols-6 gap-2 text-xs">
              <div className="p-2 bg-slate-50 rounded">Semantic: {weights.semanticWeight}</div>
              <div className="p-2 bg-slate-50 rounded">Relationship: {weights.relationshipWeight}</div>
              <div className="p-2 bg-slate-50 rounded">Language: {weights.languageWeight}</div>
              <div className="p-2 bg-slate-50 rounded">Period: {weights.periodWeight}</div>
              <div className="p-2 bg-slate-50 rounded">Category: {weights.categoryWeight}</div>
              <div className="p-2 bg-slate-50 rounded">Geo: {weights.geographicWeight}</div>
            </div>
          </section>
        )}

        <section className="bg-white p-5 rounded-xl border border-slate-200 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2">
              <label className="text-sm font-medium text-slate-700">Queue status:</label>
              <select
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value as RelationshipStatus)}
                className="border border-slate-300 rounded px-2.5 py-1 text-sm"
              >
                <option value="PROPOSED">PROPOSED</option>
                <option value="UNDER_REVIEW">UNDER_REVIEW</option>
                <option value="NEEDS_EVIDENCE">NEEDS_EVIDENCE</option>
                <option value="APPROVED">APPROVED</option>
                <option value="CONTESTED">CONTESTED</option>
              </select>
            </div>
            <input
              type="text"
              value={reviewNote}
              onChange={(e) => setReviewNote(e.target.value)}
              placeholder="Optional reviewer decision note..."
              className="px-3 py-1.5 border border-slate-300 rounded text-sm min-w-[240px]"
            />
          </div>

          {items.length === 0 ? (
            <p className="text-sm text-slate-500">No relationships in "{statusFilter}" queue.</p>
          ) : (
            <div className="space-y-3">
              {items.map((rel) => (
                <article key={rel.id} className="p-4 border border-slate-200 rounded-lg space-y-2">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="font-semibold text-sm text-indigo-700">
                      {rel.relationshipType} · {rel.proposalOrigin}
                    </span>
                    <span className="text-xs px-2 py-0.5 rounded bg-slate-100 text-slate-700">
                      {rel.status} · Evidence: {rel.evidence.length}
                    </span>
                  </div>
                  <p className="text-sm text-slate-700">{rel.description}</p>
                  {rel.evidenceAssessment && (
                    <p className="text-xs text-slate-600">Assessment: {rel.evidenceAssessment}</p>
                  )}
                  <div className="flex flex-wrap gap-2 pt-2">
                    <button
                      type="button"
                      onClick={() => handleReview(rel.id, 'APPROVE')}
                      className="text-xs px-3 py-1 rounded bg-emerald-600 text-white"
                    >
                      Approve
                    </button>
                    <button
                      type="button"
                      onClick={() => handleReview(rel.id, 'REQUEST_EVIDENCE')}
                      className="text-xs px-3 py-1 rounded bg-amber-600 text-white"
                    >
                      Request Evidence
                    </button>
                    <button
                      type="button"
                      onClick={() => handleReview(rel.id, 'MARK_CONTESTED')}
                      className="text-xs px-3 py-1 rounded border border-slate-300 text-slate-700"
                    >
                      Mark Contested
                    </button>
                    <button
                      type="button"
                      onClick={() => handleReview(rel.id, 'REJECT')}
                      className="text-xs px-3 py-1 rounded bg-red-600 text-white"
                    >
                      Reject
                    </button>
                  </div>
                </article>
              ))}
            </div>
          )}
        </section>
      </div>
    </div>
  );
};
