import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertTriangle,
  Check,
  Copy,
  Edit3,
  MessageSquare,
  Plus,
  RefreshCw,
  Send,
  ShieldAlert,
  Sparkles,
  ThumbsDown,
  ThumbsUp,
  Trash2,
} from 'lucide-react';
import { aiApi } from '../services/aiApi';
import type {
  AiAnswerResponse,
  AiMessage,
  CitationDto,
  ClaimDto,
  Conversation,
  FeedbackRating,
} from '../types/ai';
import type { SearchMode } from '../../search/types/search';
import { CitationPanel } from '../components/CitationPanel';
import { describeAnswerStatus, generateIdempotencyKey } from '../utils/citationUtils';

const RESPONSE_LANGUAGES = [
  { code: 'en', label: 'English' },
  { code: 'hi', label: 'Hindi (हिन्दी)' },
  { code: 'hne', label: 'Chhattisgarhi (छत्तीसगढ़ी)' },
  { code: 'mr', label: 'Marathi (मराठी)' },
  { code: 'sa', label: 'Sanskrit (संस्कृतम्)' },
  { code: 'ta', label: 'Tamil (தமிழ்)' },
  { code: 'te', label: 'Telugu (తెలుగు)' },
  { code: 'bn', label: 'Bengali (বাংলা)' },
  { code: 'ur', label: 'Urdu (اردو)' },
];

const SUGGESTED_QUESTIONS = [
  'What traditional festivals are associated with the harvest season in Chhattisgarh?',
  'Find oral histories describing how regional communities celebrated weddings.',
  'Compare documented regional versions of Bastar bronze craft history.',
  'Summarize documented Sohar folk songs in simple Hindi.',
];

interface RenderedTurn {
  id: string;
  role: 'USER' | 'ASSISTANT';
  content: string;
  languageCode: string;
  answerStatus?: AiMessage['answerStatus'];
  translatedAnswer?: boolean;
  claims?: ClaimDto[];
  citations?: CitationDto[];
  limitations?: string[];
  followUpSuggestions?: string[];
  createdAt?: string;
}

export function AiDiscoveryPage() {
  const [conversations, setConversations] = useState<Conversation[]>([]);
  const [historyFilter, setHistoryFilter] = useState('');
  const [activeConversationId, setActiveConversationId] = useState<string | null>(null);
  const [turns, setTurns] = useState<RenderedTurn[]>([]);
  const [selectedCitations, setSelectedCitations] = useState<CitationDto[]>([]);

  const [questionInput, setQuestionInput] = useState('');
  const [responseLanguage, setResponseLanguage] = useState('en');
  const [retrievalMode, setRetrievalMode] = useState<SearchMode>('HYBRID');

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [copiedId, setCopiedId] = useState<string | null>(null);
  const [feedbackSent, setFeedbackSent] = useState<Record<string, FeedbackRating>>({});

  async function refreshConversations(search?: string) {
    try {
      const data = await aiApi.listConversations(search);
      setConversations(data.conversations);
    } catch {
      // Ignore sidebar refresh failure if user has no chats yet
    }
  }

  useEffect(() => {
    void refreshConversations();
  }, []);

  async function openConversation(convId: string) {
    setError(null);
    setActiveConversationId(convId);
    setSelectedCitations([]);
    try {
      const msgs = await aiApi.getMessages(convId);
      const rendered: RenderedTurn[] = [];
      let latestCits: CitationDto[] = [];
      for (const m of msgs) {
        if (m.role === 'ASSISTANT') {
          try {
            const detail = await aiApi.getMessageDetail(m.id);
            latestCits = detail.citations || [];
            rendered.push(toTurnFromDetail(detail));
            continue;
          } catch {
            // Fall back to base message
          }
        }
        rendered.push({
          id: m.id,
          role: m.role,
          content: m.content,
          languageCode: m.languageCode,
          answerStatus: m.answerStatus,
          translatedAnswer: m.translatedAnswer,
          limitations: m.limitations,
          followUpSuggestions: m.followUpSuggestions,
          createdAt: m.createdAt,
        });
      }
      setTurns(rendered);
      setSelectedCitations(latestCits);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Unable to load conversation');
    }
  }

  function startNewConversation() {
    setActiveConversationId(null);
    setTurns([]);
    setSelectedCitations([]);
    setError(null);
  }

  async function handleAsk(promptText?: string) {
    const q = (promptText ?? questionInput).trim();
    if (!q || loading) return;

    setLoading(true);
    setError(null);
    const idempotencyKey = generateIdempotencyKey();

    try {
      const answer = await aiApi.askQuestion({
        question: q,
        conversationId: activeConversationId,
        responseLanguage,
        retrievalMode,
        idempotencyKey,
      });

      setActiveConversationId(answer.conversationId);
      setQuestionInput('');
      setTurns((prev) => [
        ...prev,
        {
          id: answer.questionMessageId || `user-${Date.now()}`,
          role: 'USER',
          content: q,
          languageCode: responseLanguage,
        },
        toTurnFromDetail(answer),
      ]);
      setSelectedCitations(answer.citations || []);
      await refreshConversations(historyFilter);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed generating grounded answer');
    } finally {
      setLoading(false);
    }
  }

  async function handleRename(conv: Conversation) {
    const nextTitle = window.prompt('Rename conversation:', conv.title);
    if (!nextTitle || nextTitle.trim() === conv.title) return;
    try {
      await aiApi.renameConversation(conv.id, nextTitle.trim());
      await refreshConversations(historyFilter);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Rename failed');
    }
  }

  async function handleDelete(convId: string) {
    try {
      await aiApi.deleteConversation(convId);
      if (activeConversationId === convId) {
        startNewConversation();
      }
      await refreshConversations(historyFilter);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Delete failed');
    }
  }

  async function handleRegenerate(messageId: string) {
    if (loading) return;
    setLoading(true);
    setError(null);
    try {
      const answer = await aiApi.regenerate(messageId);
      setTurns((prev) => [...prev, toTurnFromDetail(answer)]);
      setSelectedCitations(answer.citations || []);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Regeneration failed');
    } finally {
      setLoading(false);
    }
  }

  async function handleFeedback(messageId: string, rating: FeedbackRating) {
    try {
      await aiApi.submitFeedback(messageId, rating);
      setFeedbackSent((prev) => ({ ...prev, [messageId]: rating }));
    } catch {
      setError('Could not save feedback');
    }
  }

  function handleCopy(id: string, text: string) {
    void navigator.clipboard?.writeText(text);
    setCopiedId(id);
    setTimeout(() => setCopiedId(null), 1500);
  }

  function toTurnFromDetail(d: AiAnswerResponse): RenderedTurn {
    return {
      id: d.messageId,
      role: d.role,
      content: d.answer,
      languageCode: d.responseLanguage,
      answerStatus: d.answerStatus,
      translatedAnswer: d.translatedAnswer,
      claims: d.claims,
      citations: d.citations,
      limitations: d.limitations,
      followUpSuggestions: d.followUpSuggestions,
      createdAt: d.createdAt,
    };
  }

  return (
    <div className="min-h-screen bg-gray-50 flex flex-col">
      <header className="bg-white border-b border-gray-200 px-6 py-3 flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <Sparkles className="h-5 w-5 text-blue-600" />
          <h1 className="text-lg font-bold text-gray-900">EchoArchive AI Cultural Discovery</h1>
        </div>
        <div className="flex items-center gap-4 text-sm">
          <Link to="/search" className="text-gray-600 hover:text-gray-900">Search Archive</Link>
          <Link to="/ai/admin" className="text-gray-600 hover:text-gray-900">AI Governance</Link>
          <Link to="/dashboard" className="text-gray-600 hover:text-gray-900">Dashboard</Link>
        </div>
      </header>

      <div className="flex-1 max-w-7xl w-full mx-auto grid grid-cols-1 lg:grid-cols-12 gap-4 p-4">
        {/* Sidebar: Conversation History */}
        <aside className="lg:col-span-3 bg-white rounded-lg border border-gray-200 p-3 flex flex-col gap-3 h-[80vh]">
          <button
            type="button"
            onClick={startNewConversation}
            className="w-full inline-flex items-center justify-center gap-2 px-3 py-2 rounded-md bg-blue-600 text-white text-sm font-medium hover:bg-blue-700"
          >
            <Plus className="h-4 w-4" />
            New Conversation
          </button>

          <input
            type="search"
            value={historyFilter}
            onChange={(e) => {
              setHistoryFilter(e.target.value);
              void refreshConversations(e.target.value);
            }}
            placeholder="Filter recent chats..."
            className="w-full px-2.5 py-1.5 text-xs border border-gray-300 rounded-md"
          />

          <div className="flex-1 overflow-y-auto space-y-1.5">
            {conversations.length === 0 ? (
              <p className="text-xs text-gray-500 p-2">No saved conversations yet.</p>
            ) : (
              conversations.map((c) => (
                <div
                  key={c.id}
                  className={`group rounded-md p-2 text-xs border transition-colors ${
                    activeConversationId === c.id
                      ? 'bg-blue-50 border-blue-200 text-blue-900'
                      : 'border-transparent hover:bg-gray-50 text-gray-700'
                  }`}
                >
                  <button
                    type="button"
                    onClick={() => void openConversation(c.id)}
                    className="w-full text-left flex items-start gap-2"
                  >
                    <MessageSquare className="h-3.5 w-3.5 mt-0.5 shrink-0" />
                    <span className="font-medium line-clamp-2 flex-1">{c.title}</span>
                  </button>
                  <div className="mt-1 flex items-center justify-end gap-2 text-gray-400">
                    <button
                      type="button"
                      aria-label={`Rename ${c.title}`}
                      onClick={() => void handleRename(c)}
                      className="hover:text-gray-700"
                    >
                      <Edit3 className="h-3 w-3" />
                    </button>
                    <button
                      type="button"
                      aria-label={`Delete ${c.title}`}
                      onClick={() => void handleDelete(c.id)}
                      className="hover:text-red-600"
                    >
                      <Trash2 className="h-3 w-3" />
                    </button>
                  </div>
                </div>
              ))
            )}
          </div>
        </aside>

        {/* Center Chat Area */}
        <section className="lg:col-span-6 bg-white rounded-lg border border-gray-200 flex flex-col h-[80vh]">
          <div className="flex-1 overflow-y-auto p-5 space-y-4">
            {turns.length === 0 ? (
              <div className="space-y-5 py-6">
                <div className="rounded-lg bg-blue-50 border border-blue-100 p-4">
                  <h2 className="text-base font-semibold text-blue-950">Welcome to EchoArchive Research Assistant</h2>
                  <p className="mt-1 text-xs text-blue-900 leading-relaxed">
                    Answers are grounded strictly in cultural heritage records you are authorized to access.
                    When archive sources conflict or lack proof, the assistant abstains rather than guessing.
                  </p>
                </div>

                <div>
                  <h3 className="text-xs font-semibold uppercase text-gray-500 mb-2">Suggested Research Questions</h3>
                  <div className="grid gap-2">
                    {SUGGESTED_QUESTIONS.map((q) => (
                      <button
                        key={q}
                        type="button"
                        onClick={() => void handleAsk(q)}
                        className="text-left text-xs px-3 py-2.5 rounded-md border border-gray-200 hover:border-blue-300 hover:bg-blue-50/40 text-gray-800"
                      >
                        {q}
                      </button>
                    ))}
                  </div>
                </div>
              </div>
            ) : (
              turns.map((turn) => {
                const badge = describeAnswerStatus(turn.answerStatus);
                return (
                  <div
                    key={turn.id}
                    className={`rounded-lg p-4 ${
                      turn.role === 'USER'
                        ? 'bg-blue-600 text-white ml-10'
                        : 'bg-gray-50 border border-gray-200 text-gray-900 mr-4'
                    }`}
                  >
                    {turn.role === 'ASSISTANT' && (
                      <div className="flex flex-wrap items-center justify-between gap-2 mb-2">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className={`text-[11px] font-medium px-2 py-0.5 rounded border ${badge.tone}`}>
                            {badge.label}
                          </span>
                          {turn.translatedAnswer && (
                            <span className="text-[11px] px-2 py-0.5 rounded bg-purple-50 text-purple-700 border border-purple-200">
                              AI-Generated Translation Notice
                            </span>
                          )}
                        </div>
                        {turn.citations && turn.citations.length > 0 && (
                          <button
                            type="button"
                            onClick={() => setSelectedCitations(turn.citations || [])}
                            className="text-[11px] text-blue-600 hover:underline font-medium"
                          >
                            View {turn.citations.length} citations
                          </button>
                        )}
                      </div>
                    )}

                    <p className="text-sm whitespace-pre-wrap leading-relaxed">{turn.content}</p>

                    {turn.claims && turn.claims.length > 0 && (
                      <div className="mt-3 pt-3 border-t border-gray-200 space-y-1.5">
                        <p className="text-[11px] font-semibold uppercase text-gray-500">Claim-Level Grounding</p>
                        {turn.claims.map((c) => (
                          <div key={c.claimId} className="text-xs text-gray-700 flex items-start gap-2">
                            <span className="px-1.5 py-0.5 rounded bg-emerald-50 text-emerald-700 font-mono text-[10px]">
                              {c.groundingStatus}
                            </span>
                            <span>
                              {c.text}{' '}
                              {c.citationIds.map((cid) => (
                                <span key={cid} className="text-blue-600 font-mono text-[11px]">[{cid}]</span>
                              ))}
                            </span>
                          </div>
                        ))}
                      </div>
                    )}

                    {turn.limitations && turn.limitations.length > 0 && (
                      <div className="mt-3 rounded bg-amber-50 border border-amber-200 p-2 text-xs text-amber-900 flex items-start gap-2">
                        <AlertTriangle className="h-4 w-4 shrink-0 mt-0.5" />
                        <ul className="list-disc list-inside space-y-0.5">
                          {turn.limitations.map((lim, i) => (
                            <li key={i}>{lim}</li>
                          ))}
                        </ul>
                      </div>
                    )}

                    {turn.followUpSuggestions && turn.followUpSuggestions.length > 0 && (
                      <div className="mt-3 flex flex-wrap gap-1.5">
                        {turn.followUpSuggestions.map((f) => (
                          <button
                            key={f}
                            type="button"
                            onClick={() => void handleAsk(f)}
                            className="text-[11px] px-2.5 py-1 rounded-full bg-white border border-gray-300 text-gray-700 hover:border-blue-400"
                          >
                            {f}
                          </button>
                        ))}
                      </div>
                    )}

                    {turn.role === 'ASSISTANT' && (
                      <div className="mt-3 pt-2 border-t border-gray-200 flex flex-wrap items-center justify-between gap-2 text-xs text-gray-500">
                        <div className="flex items-center gap-2">
                          <button
                            type="button"
                            onClick={() => void handleFeedback(turn.id, 'HELPFUL')}
                            className={`p-1 rounded hover:bg-gray-200 ${feedbackSent[turn.id] === 'HELPFUL' ? 'text-emerald-700' : ''}`}
                            title="Helpful"
                          >
                            <ThumbsUp className="h-3.5 w-3.5" />
                          </button>
                          <button
                            type="button"
                            onClick={() => void handleFeedback(turn.id, 'NOT_HELPFUL')}
                            className={`p-1 rounded hover:bg-gray-200 ${feedbackSent[turn.id] === 'NOT_HELPFUL' ? 'text-red-700' : ''}`}
                            title="Not helpful"
                          >
                            <ThumbsDown className="h-3.5 w-3.5" />
                          </button>
                        </div>
                        <div className="flex items-center gap-3">
                          <button
                            type="button"
                            onClick={() => handleCopy(turn.id, turn.content)}
                            className="inline-flex items-center gap-1 hover:text-gray-800"
                          >
                            {copiedId === turn.id ? <Check className="h-3.5 w-3.5 text-emerald-600" /> : <Copy className="h-3.5 w-3.5" />}
                            {copiedId === turn.id ? 'Copied' : 'Copy'}
                          </button>
                          <button
                            type="button"
                            onClick={() => void handleRegenerate(turn.id)}
                            className="inline-flex items-center gap-1 hover:text-gray-800"
                          >
                            <RefreshCw className="h-3.5 w-3.5" />
                            Regenerate
                          </button>
                        </div>
                      </div>
                    )}
                  </div>
                );
              })
            )}

            {loading && (
              <div className="rounded-lg bg-blue-50 border border-blue-100 p-3 text-xs text-blue-800 flex items-center gap-2">
                <RefreshCw className="h-4 w-4 animate-spin" />
                Retrieving authorized archive evidence and validating citations...
              </div>
            )}

            {error && (
              <div className="rounded-lg bg-red-50 border border-red-200 p-3 text-xs text-red-800 flex items-center justify-between gap-2">
                <span className="flex items-center gap-1.5">
                  <ShieldAlert className="h-4 w-4 shrink-0" />
                  {error}
                </span>
                <button
                  type="button"
                  onClick={() => setError(null)}
                  className="underline font-medium"
                >
                  Dismiss
                </button>
              </div>
            )}
          </div>

          <form
            onSubmit={(e) => {
              e.preventDefault();
              void handleAsk();
            }}
            className="border-t border-gray-200 p-3 space-y-2 bg-white rounded-b-lg"
          >
            <div className="flex flex-wrap items-center gap-2 text-xs">
              <label className="text-gray-600">Response Language:</label>
              <select
                value={responseLanguage}
                onChange={(e) => setResponseLanguage(e.target.value)}
                aria-label="Response language"
                className="border border-gray-300 rounded px-2 py-1 text-xs"
              >
                {RESPONSE_LANGUAGES.map((l) => (
                  <option key={l.code} value={l.code}>{l.label}</option>
                ))}
              </select>
              <select
                value={retrievalMode}
                onChange={(e) => setRetrievalMode(e.target.value as SearchMode)}
                aria-label="Retrieval mode"
                className="border border-gray-300 rounded px-2 py-1 text-xs"
              >
                <option value="HYBRID">Hybrid Search (Recommended)</option>
                <option value="SEMANTIC">Semantic</option>
                <option value="KEYWORD">Keyword</option>
              </select>
            </div>

            <div className="flex gap-2">
              <input
                type="text"
                value={questionInput}
                onChange={(e) => setQuestionInput(e.target.value)}
                placeholder="Ask a cultural heritage research question..."
                className="flex-1 border border-gray-300 rounded-md px-3 py-2 text-sm focus:ring-2 focus:ring-blue-500"
              />
              <button
                type="submit"
                disabled={loading || !questionInput.trim()}
                className="inline-flex items-center gap-1.5 px-4 py-2 rounded-md bg-blue-600 text-white text-sm font-medium hover:bg-blue-700 disabled:opacity-50"
              >
                <Send className="h-4 w-4" />
                Ask
              </button>
            </div>
          </form>
        </section>

        {/* Right Citation Panel */}
        <div className="lg:col-span-3">
          <CitationPanel citations={selectedCitations} />
        </div>
      </div>
    </div>
  );
}
