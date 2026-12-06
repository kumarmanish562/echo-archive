import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, CheckCircle2, FilePlus2, HelpCircle, XCircle } from 'lucide-react';
import { communityApi } from '../services/communityApi';
import type { ContributionType, KnowledgeContribution, ReviewDecision } from '../types/community';
import { formatContributionStatusBadge } from '../utils/communityUtils';

const CONTRIBUTION_TYPES: ContributionType[] = [
  'CULTURAL_CONTEXT',
  'METADATA_CORRECTION',
  'TRANSLATION_SUGGESTION',
  'TRANSCRIPTION_CORRECTION',
  'SOURCE_ADDITION',
  'HISTORICAL_NOTE',
  'ALTERNATIVE_INTERPRETATION',
];

export function ContributionWorkspacePage() {
  const [contributions, setContributions] = useState<KnowledgeContribution[]>([]);
  const [reviewQueue, setReviewQueue] = useState<KnowledgeContribution[]>([]);
  const [orgIdInput, setOrgIdInput] = useState('');
  const [recordIdInput, setRecordIdInput] = useState('');
  const [contribType, setContribType] = useState<ContributionType>('CULTURAL_CONTEXT');
  const [title, setTitle] = useState('');
  const [proposedDesc, setProposedDesc] = useState('');
  const [reviewNotes, setReviewNotes] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  async function loadContributions() {
    try {
      const list = await communityApi.listContributions();
      setContributions(list);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Unable to load contributions');
    }
  }

  useEffect(() => {
    void loadContributions();
  }, []);

  async function handleSubmitProposal(e: React.FormEvent) {
    e.preventDefault();
    if (!recordIdInput.trim() || !title.trim() || !proposedDesc.trim()) return;
    setError(null);
    setMessage(null);
    try {
      await communityApi.createContribution({
        archiveRecordId: recordIdInput.trim(),
        contributionType: contribType,
        title: title.trim(),
        proposedContent: { description: proposedDesc.trim() },
        submitImmediately: true,
        idempotencyKey: `ui-${Date.now()}`,
      });
      setTitle('');
      setProposedDesc('');
      setMessage('Proposal submitted to review queue cleanly without overwriting original archive record.');
      await loadContributions();
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Submission failed');
    }
  }

  async function handleLoadReviewQueue() {
    if (!orgIdInput.trim()) return;
    setError(null);
    try {
      setReviewQueue(await communityApi.listReviewQueue(orgIdInput.trim()));
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Review queue access denied');
    }
  }

  async function handleReviewDecision(id: string, decision: ReviewDecision) {
    const note = (reviewNotes[id] || '').trim() || `Decision: ${decision}`;
    setError(null);
    try {
      await communityApi.submitReview(id, decision, note);
      setMessage(`Review decision (${decision}) recorded cleanly.`);
      await handleLoadReviewQueue();
      await loadContributions();
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Review action denied or invalid');
    }
  }

  return (
    <div className="min-h-screen bg-gray-50 p-6">
      <div className="max-w-7xl mx-auto space-y-6">
        <div className="flex items-center justify-between">
          <Link to="/community" className="inline-flex items-center gap-1.5 text-sm text-blue-600 hover:underline">
            <ArrowLeft className="h-4 w-4" />
            Back to Community Hub
          </Link>
        </div>

        <h1 className="text-2xl font-bold text-gray-900">Knowledge Contribution & Review Workspace</h1>
        {error && <div className="rounded bg-red-50 border border-red-200 p-3 text-xs text-red-800">{error}</div>}
        {message && <div className="rounded bg-emerald-50 border border-emerald-200 p-3 text-xs text-emerald-800">{message}</div>}

        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <form onSubmit={(e) => void handleSubmitProposal(e)} className="bg-white rounded-lg border p-5 space-y-3">
            <h2 className="font-semibold text-gray-900 flex items-center gap-2">
              <FilePlus2 className="h-4 w-4 text-blue-600" />
              Propose Knowledge Improvement
            </h2>
            <input
              type="text"
              value={recordIdInput}
              onChange={(e) => setRecordIdInput(e.target.value)}
              placeholder="Target Archive Record UUID..."
              className="w-full border border-gray-300 rounded px-3 py-2 text-xs"
            />
            <select
              value={contribType}
              onChange={(e) => setContribType(e.target.value as ContributionType)}
              className="w-full border border-gray-300 rounded px-3 py-2 text-xs"
            >
              {CONTRIBUTION_TYPES.map((t) => (
                <option key={t} value={t}>{t.replace(/_/g, ' ')}</option>
              ))}
            </select>
            <input
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Proposal summary title..."
              className="w-full border border-gray-300 rounded px-3 py-2 text-xs"
            />
            <textarea
              value={proposedDesc}
              onChange={(e) => setProposedDesc(e.target.value)}
              placeholder="Proposed historical note, translation, or cultural context..."
              rows={4}
              className="w-full border border-gray-300 rounded px-3 py-2 text-xs"
            />
            <button type="submit" className="px-4 py-2 bg-blue-600 text-white rounded text-xs font-medium hover:bg-blue-700">
              Submit Proposal for Review
            </button>
          </form>

          <section className="bg-white rounded-lg border p-5 space-y-3">
            <h2 className="font-semibold text-gray-900">Reviewer Queue (Authorized Organizations)</h2>
            <div className="flex gap-2">
              <input
                type="text"
                value={orgIdInput}
                onChange={(e) => setOrgIdInput(e.target.value)}
                placeholder="Organization UUID..."
                className="flex-1 border border-gray-300 rounded px-3 py-1.5 text-xs"
              />
              <button
                type="button"
                onClick={() => void handleLoadReviewQueue()}
                className="px-3 py-1.5 bg-gray-900 text-white rounded text-xs font-medium"
              >
                Load Queue
              </button>
            </div>
            {reviewQueue.length === 0 ? (
              <p className="text-xs text-gray-500">Enter an organization ID where you hold review permissions.</p>
            ) : (
              <div className="space-y-3">
                {reviewQueue.map((item) => (
                  <div key={item.id} className="border rounded p-3 text-xs space-y-2">
                    <div className="font-semibold text-gray-900">{item.title}</div>
                    <div className="text-gray-600 bg-gray-50 p-2 rounded">
                      Proposed: {JSON.stringify(item.proposedContent)}
                    </div>
                    <input
                      type="text"
                      value={reviewNotes[item.id] || ''}
                      onChange={(e) => setReviewNotes((p) => ({ ...p, [item.id]: e.target.value }))}
                      placeholder="Reviewer rationale..."
                      className="w-full border border-gray-300 rounded px-2 py-1 text-xs"
                    />
                    <div className="flex flex-wrap gap-2">
                      <button
                        type="button"
                        onClick={() => void handleReviewDecision(item.id, 'APPROVE')}
                        className="inline-flex items-center gap-1 px-2.5 py-1 bg-emerald-600 text-white rounded"
                      >
                        <CheckCircle2 className="h-3.5 w-3.5" /> Approve (Create Version)
                      </button>
                      <button
                        type="button"
                        onClick={() => void handleReviewDecision(item.id, 'REQUEST_CLARIFICATION')}
                        className="inline-flex items-center gap-1 px-2.5 py-1 bg-amber-600 text-white rounded"
                      >
                        <HelpCircle className="h-3.5 w-3.5" /> Clarification
                      </button>
                      <button
                        type="button"
                        onClick={() => void handleReviewDecision(item.id, 'REJECT')}
                        className="inline-flex items-center gap-1 px-2.5 py-1 bg-red-600 text-white rounded"
                      >
                        <XCircle className="h-3.5 w-3.5" /> Reject
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </section>
        </div>

        <section className="bg-white rounded-lg border p-5 space-y-3">
          <h2 className="font-semibold text-gray-900">Submitted Proposals & Status History</h2>
          {contributions.map((c) => {
            const badge = formatContributionStatusBadge(c.status);
            return (
              <div key={c.id} className="flex flex-wrap items-center justify-between gap-2 border-b py-2 last:border-none text-xs">
                <div>
                  <span className="font-semibold text-gray-900">{c.title}</span>
                  <span className="text-gray-500 ml-2">
                    ({c.contributionType.replace(/_/g, ' ')}, base v{c.baseRecordVersion}
                    {c.appliedRecordVersion ? ` → v${c.appliedRecordVersion}` : ''})
                  </span>
                </div>
                <div className="flex items-center gap-2">
                  <span className={`px-2 py-0.5 rounded border ${badge.className}`}>{badge.label}</span>
                  {(c.status === 'DRAFT' || c.status === 'SUBMITTED' || c.status === 'NEEDS_CLARIFICATION') && (
                    <button
                      type="button"
                      onClick={() => void communityApi.withdrawContribution(c.id).then(loadContributions)}
                      className="text-red-600 hover:underline"
                    >
                      Withdraw
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </section>
      </div>
    </div>
  );
}
