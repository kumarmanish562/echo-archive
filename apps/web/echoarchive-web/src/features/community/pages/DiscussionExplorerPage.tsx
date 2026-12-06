import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, ArrowLeft, Bookmark, CheckCircle2, Flag, MessageSquarePlus, Send } from 'lucide-react';
import { communityApi } from '../services/communityApi';
import type {
  Annotation,
  Discussion,
  DiscussionCategory,
  DiscussionComment,
} from '../types/community';
import { canEditDiscussionStatus } from '../utils/communityUtils';

const CATEGORIES: DiscussionCategory[] = [
  'GENERAL_QUESTION',
  'HISTORICAL_CONTEXT',
  'TRANSLATION_HELP',
  'SOURCE_REQUEST',
  'METADATA_CORRECTION',
  'CULTURAL_INTERPRETATION',
  'RESEARCH_DISCUSSION',
];

export function DiscussionExplorerPage() {
  const [discussions, setDiscussions] = useState<Discussion[]>([]);
  const [selected, setSelected] = useState<Discussion | null>(null);
  const [comments, setComments] = useState<DiscussionComment[]>([]);
  const [annotations, setAnnotations] = useState<Annotation[]>([]);
  const [categoryFilter, setCategoryFilter] = useState<string>('');

  const [newTitle, setNewTitle] = useState('');
  const [newDesc, setNewDesc] = useState('');
  const [newCat, setNewCat] = useState<DiscussionCategory>('HISTORICAL_CONTEXT');
  const [commentText, setCommentText] = useState('');
  const [replyToId, setReplyToId] = useState<string | null>(null);

  const [statusMessage, setStatusMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  async function loadList() {
    setError(null);
    try {
      const items = await communityApi.listDiscussions(categoryFilter ? (categoryFilter as DiscussionCategory) : undefined);
      setDiscussions(items);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Unable to load discussions');
    }
  }

  useEffect(() => {
    void loadList();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [categoryFilter]);

  async function selectDiscussion(d: Discussion) {
    setSelected(d);
    setReplyToId(null);
    try {
      const [cList, annList] = await Promise.all([
        communityApi.listComments(d.id),
        d.archiveRecordId ? communityApi.listRecordAnnotations(d.archiveRecordId) : Promise.resolve([]),
      ]);
      setComments(cList);
      setAnnotations(annList);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Unable to load discussion details');
    }
  }

  async function handleCreateDiscussion(e: React.FormEvent) {
    e.preventDefault();
    if (!newTitle.trim() || !newDesc.trim()) return;
    try {
      const created = await communityApi.createDiscussion({
        title: newTitle.trim(),
        description: newDesc.trim(),
        category: newCat,
        visibility: 'PUBLIC',
      });
      setNewTitle('');
      setNewDesc('');
      await loadList();
      await selectDiscussion(created);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Unable to create discussion');
    }
  }

  async function handleAddComment(e: React.FormEvent) {
    e.preventDefault();
    if (!selected || !commentText.trim()) return;
    try {
      await communityApi.addComment(selected.id, commentText.trim(), replyToId);
      setCommentText('');
      setReplyToId(null);
      await selectDiscussion(selected);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Unable to post reply');
    }
  }

  async function handleReportComment(commentId: string) {
    try {
      await communityApi.submitReport({
        targetType: 'COMMENT',
        targetId: commentId,
        reason: 'CULTURAL_SENSITIVITY',
        description: 'Flagged by community reviewer for moderator check.',
      });
      setStatusMessage('Report submitted confidentially for moderator review.');
    } catch {
      setError('Could not submit report');
    }
  }

  return (
    <div className="min-h-screen bg-gray-50 p-6">
      <div className="max-w-7xl mx-auto space-y-5">
        <div className="flex items-center justify-between">
          <Link to="/community" className="inline-flex items-center gap-1.5 text-sm text-blue-600 hover:underline">
            <ArrowLeft className="h-4 w-4" />
            Back to Community Hub
          </Link>
          <select
            value={categoryFilter}
            onChange={(e) => setCategoryFilter(e.target.value)}
            aria-label="Filter discussions by category"
            className="border border-gray-300 rounded-md px-3 py-1.5 text-xs bg-white"
          >
            <option value="">All Categories</option>
            {CATEGORIES.map((c) => (
              <option key={c} value={c}>{c.replace(/_/g, ' ')}</option>
            ))}
          </select>
        </div>

        {error && <div className="rounded bg-red-50 border border-red-200 p-3 text-xs text-red-800">{error}</div>}
        {statusMessage && <div className="rounded bg-emerald-50 border border-emerald-200 p-3 text-xs text-emerald-800">{statusMessage}</div>}

        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
          {/* Left column: Start discussion & List */}
          <div className="lg:col-span-5 space-y-4">
            <form onSubmit={(e) => void handleCreateDiscussion(e)} className="bg-white rounded-lg border p-4 space-y-3">
              <h2 className="text-sm font-semibold text-gray-900 flex items-center gap-1.5">
                <MessageSquarePlus className="h-4 w-4 text-blue-600" />
                Start Cultural Discussion
              </h2>
              <input
                type="text"
                value={newTitle}
                onChange={(e) => setNewTitle(e.target.value)}
                placeholder="Discussion title..."
                className="w-full border border-gray-300 rounded px-2.5 py-1.5 text-xs"
              />
              <textarea
                value={newDesc}
                onChange={(e) => setNewDesc(e.target.value)}
                placeholder="Describe historical question, dialect nuance, or context..."
                rows={3}
                className="w-full border border-gray-300 rounded px-2.5 py-1.5 text-xs"
              />
              <div className="flex items-center gap-2">
                <select
                  value={newCat}
                  onChange={(e) => setNewCat(e.target.value as DiscussionCategory)}
                  className="border border-gray-300 rounded px-2 py-1 text-xs flex-1"
                >
                  {CATEGORIES.map((c) => (
                    <option key={c} value={c}>{c.replace(/_/g, ' ')}</option>
                  ))}
                </select>
                <button type="submit" className="px-3 py-1.5 bg-blue-600 text-white rounded text-xs font-medium hover:bg-blue-700">
                  Post
                </button>
              </div>
            </form>

            <div className="bg-white rounded-lg border divide-y">
              {discussions.length === 0 ? (
                <p className="p-4 text-xs text-gray-500">No discussions found for this filter.</p>
              ) : (
                discussions.map((d) => (
                  <button
                    key={d.id}
                    type="button"
                    onClick={() => void selectDiscussion(d)}
                    className={`w-full text-left p-4 hover:bg-gray-50 ${selected?.id === d.id ? 'bg-blue-50/50' : ''}`}
                  >
                    <div className="font-semibold text-sm text-gray-900">{d.title}</div>
                    <div className="text-xs text-gray-500 mt-1">
                      {d.category.replace(/_/g, ' ')} · <span className="font-medium">{d.status}</span>
                    </div>
                  </button>
                ))
              )}
            </div>
          </div>

          {/* Right column: Thread & Annotations */}
          <div className="lg:col-span-7 space-y-4">
            {!selected ? (
              <div className="bg-white rounded-lg border p-10 text-center text-sm text-gray-500">
                Select a discussion thread to view replies and linked archive annotations.
              </div>
            ) : (
              <div className="bg-white rounded-lg border p-5 space-y-4">
                <div className="flex flex-wrap items-start justify-between gap-2">
                  <div>
                    <h2 className="text-lg font-bold text-gray-900">{selected.title}</h2>
                    <p className="text-xs text-gray-500">{selected.category.replace(/_/g, ' ')} · {selected.status}</p>
                  </div>
                  <div className="flex items-center gap-2 text-xs">
                    <button
                      type="button"
                      onClick={() => void communityApi.followDiscussion(selected.id).then(() => setStatusMessage('Following discussion updates'))}
                      className="inline-flex items-center gap-1 px-2.5 py-1 border rounded text-gray-700 hover:bg-gray-50"
                    >
                      <Bookmark className="h-3.5 w-3.5" /> Follow
                    </button>
                    {canEditDiscussionStatus(selected.status) && (
                      <button
                        type="button"
                        onClick={() => void communityApi.resolveDiscussion(selected.id).then(selectDiscussion)}
                        className="inline-flex items-center gap-1 px-2.5 py-1 bg-emerald-600 text-white rounded hover:bg-emerald-700"
                      >
                        <CheckCircle2 className="h-3.5 w-3.5" /> Resolve
                      </button>
                    )}
                  </div>
                </div>

                <p className="text-sm text-gray-800 whitespace-pre-wrap">{selected.description}</p>

                {annotations.length > 0 && (
                  <div className="rounded-md bg-gray-50 border p-3 space-y-2">
                    <h3 className="text-xs font-semibold uppercase text-gray-600">Record Annotations</h3>
                    {annotations.map((ann) => (
                      <div key={ann.id} className="text-xs bg-white border rounded p-2">
                        <div className="flex items-center justify-between text-gray-500">
                          <span>{ann.targetType} · v{ann.sourceVersion}</span>
                          {ann.status === 'STALE' && (
                            <span className="inline-flex items-center gap-1 text-amber-700 font-semibold">
                              <AlertCircle className="h-3 w-3" /> STALE (re-anchor needed)
                            </span>
                          )}
                        </div>
                        <p className="mt-1 text-gray-800">{ann.content}</p>
                      </div>
                    ))}
                  </div>
                )}

                <div className="pt-3 border-t space-y-2.5">
                  <h3 className="text-xs font-semibold uppercase text-gray-500">Threaded Comments ({comments.length})</h3>
                  {comments.map((c) => (
                    <div
                      key={c.id}
                      style={{ marginLeft: `${Math.min(4, c.depth) * 16}px` }}
                      className="rounded border border-gray-200 p-3 text-xs space-y-1"
                    >
                      <p className="text-gray-900">{c.content}</p>
                      <div className="flex items-center gap-3 text-gray-500">
                        <span>{c.status}</span>
                        <button type="button" onClick={() => setReplyToId(c.id)} className="text-blue-600 hover:underline">
                          Reply
                        </button>
                        <button type="button" onClick={() => void handleReportComment(c.id)} className="inline-flex items-center gap-1 hover:text-red-600">
                          <Flag className="h-3 w-3" /> Report
                        </button>
                      </div>
                    </div>
                  ))}
                </div>

                {canEditDiscussionStatus(selected.status) && (
                  <form onSubmit={(e) => void handleAddComment(e)} className="pt-2 flex gap-2">
                    <input
                      type="text"
                      value={commentText}
                      onChange={(e) => setCommentText(e.target.value)}
                      placeholder={replyToId ? 'Write threaded reply...' : 'Add comment to discussion...'}
                      className="flex-1 border border-gray-300 rounded px-3 py-1.5 text-xs"
                    />
                    <button type="submit" className="inline-flex items-center gap-1 px-3 py-1.5 bg-blue-600 text-white rounded text-xs font-medium">
                      <Send className="h-3.5 w-3.5" /> Reply
                    </button>
                  </form>
                )}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
