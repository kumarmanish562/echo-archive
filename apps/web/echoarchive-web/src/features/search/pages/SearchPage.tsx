import React, { useEffect, useState } from 'react';
import { useSearchParams, Link } from 'react-router-dom';
import { Search, SlidersHorizontal, AlertCircle, Database } from 'lucide-react';
import { searchApi } from '../services/searchApi';
import type { KnowledgeSourceType, SearchMode, SearchResponse } from '../types/search';
import { SearchResultCard } from '../components/SearchResultCard';

const LANGUAGES = [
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

const SOURCE_TYPES: { value: KnowledgeSourceType; label: string }[] = [
  { value: 'ARCHIVE_DESCRIPTION', label: 'Archive Descriptions' },
  { value: 'TRANSCRIPTION_SEGMENT', label: 'Transcriptions' },
  { value: 'TRANSLATION', label: 'Translations' },
  { value: 'TERMINOLOGY_ENTRY', label: 'Terminology' },
  { value: 'VERIFICATION_ASSESSMENT', label: 'Verification Assessments' },
  { value: 'PDF_DOCUMENT', label: 'PDF Pages' },
  { value: 'MEDIA_TRANSCRIPT', label: 'Audio/Video Transcripts' },
];

export function SearchPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const initialQ = searchParams.get('q') || '';
  const initialMode = (searchParams.get('mode') as SearchMode) || 'HYBRID';

  const [queryInput, setQueryInput] = useState(initialQ);
  const [mode, setMode] = useState<SearchMode>(initialMode);
  const [selectedLang, setSelectedLang] = useState<string>(searchParams.get('lang') || '');
  const [selectedSourceType, setSelectedSourceType] = useState<string>(searchParams.get('sourceType') || '');
  const [verifiedOnly, setVerifiedOnly] = useState<boolean>(searchParams.get('verifiedOnly') === 'true');
  const [page, setPage] = useState<number>(0);

  const [loading, setLoading] = useState<boolean>(false);
  const [error, setError] = useState<string | null>(null);
  const [data, setData] = useState<SearchResponse | null>(null);

  async function runSearch(targetPage = page) {
    setLoading(true);
    setError(null);
    try {
      const response = await searchApi.search({
        query: queryInput.trim(),
        mode,
        languageCodes: selectedLang ? [selectedLang] : [],
        categoryIds: [],
        collectionIds: [],
        sourceTypes: selectedSourceType ? [selectedSourceType as KnowledgeSourceType] : [],
        verifiedOnly,
        page: targetPage,
        size: 10,
      });
      setData(response);
    } catch (err: unknown) {
      const message = err instanceof Error ? err.message : 'Search request failed. Please try again.';
      setError(message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    if (initialQ) {
      void runSearch(0);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setPage(0);
    const nextParams = new URLSearchParams();
    if (queryInput.trim()) nextParams.set('q', queryInput.trim());
    nextParams.set('mode', mode);
    if (selectedLang) nextParams.set('lang', selectedLang);
    if (selectedSourceType) nextParams.set('sourceType', selectedSourceType);
    if (verifiedOnly) nextParams.set('verifiedOnly', 'true');
    setSearchParams(nextParams);
    void runSearch(0);
  }

  return (
    <div className="min-h-screen bg-gray-50 py-8">
      <div className="max-w-6xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex flex-wrap items-center justify-between gap-4 mb-6">
          <div>
            <h1 className="text-2xl font-bold text-gray-900">Knowledge Search & Discovery</h1>
            <p className="text-sm text-gray-600">
              Multilingual, permission-aware hybrid search across archive records, transcripts, translations, and verified knowledge.
            </p>
          </div>
          <Link
            to="/search/admin"
            className="inline-flex items-center gap-1.5 px-3 py-2 rounded-md border border-gray-300 bg-white text-sm font-medium text-gray-700 hover:bg-gray-50"
          >
            <Database className="h-4 w-4" />
            Index Administration
          </Link>
        </div>

        <form onSubmit={handleSubmit} className="bg-white rounded-lg shadow-sm border border-gray-200 p-4 mb-6 space-y-4">
          <div className="flex flex-col sm:flex-row gap-3">
            <div className="relative flex-1">
              <Search className="h-5 w-5 text-gray-400 absolute left-3 top-2.5" />
              <input
                type="text"
                value={queryInput}
                onChange={(e) => setQueryInput(e.target.value)}
                placeholder="Search oral histories, manuscripts, terms, or cultural concepts..."
                aria-label="Search query"
                className="w-full pl-10 pr-4 py-2 border border-gray-300 rounded-md focus:ring-2 focus:ring-blue-500 focus:border-blue-500 text-sm"
              />
            </div>

            <select
              aria-label="Search mode"
              value={mode}
              onChange={(e) => setMode(e.target.value as SearchMode)}
              className="px-3 py-2 border border-gray-300 rounded-md text-sm bg-white"
            >
              <option value="HYBRID">Hybrid (RRF Default)</option>
              <option value="SEMANTIC">Semantic (pgvector)</option>
              <option value="KEYWORD">Keyword (Full-Text)</option>
            </select>

            <button
              type="submit"
              disabled={loading}
              className="px-5 py-2 bg-blue-600 text-white rounded-md text-sm font-medium hover:bg-blue-700 disabled:opacity-50"
            >
              {loading ? 'Searching...' : 'Search'}
            </button>
          </div>

          <div className="flex flex-wrap items-center gap-3 pt-2 border-t border-gray-100">
            <span className="inline-flex items-center gap-1 text-xs font-medium text-gray-500">
              <SlidersHorizontal className="h-3.5 w-3.5" />
              Filters:
            </span>

            <select
              aria-label="Language filter"
              value={selectedLang}
              onChange={(e) => setSelectedLang(e.target.value)}
              className="px-2.5 py-1.5 border border-gray-300 rounded-md text-xs bg-white"
            >
              <option value="">All languages</option>
              {LANGUAGES.map((l) => (
                <option key={l.code} value={l.code}>
                  {l.label}
                </option>
              ))}
            </select>

            <select
              aria-label="Source type filter"
              value={selectedSourceType}
              onChange={(e) => setSelectedSourceType(e.target.value)}
              className="px-2.5 py-1.5 border border-gray-300 rounded-md text-xs bg-white"
            >
              <option value="">All source types</option>
              {SOURCE_TYPES.map((st) => (
                <option key={st.value} value={st.value}>
                  {st.label}
                </option>
              ))}
            </select>

            <label className="inline-flex items-center gap-1.5 text-xs text-gray-700 cursor-pointer">
              <input
                type="checkbox"
                checked={verifiedOnly}
                onChange={(e) => setVerifiedOnly(e.target.checked)}
                className="rounded border-gray-300 text-blue-600 focus:ring-blue-500"
              />
              Verified sources only
            </label>
          </div>
        </form>

        {error && (
          <div role="alert" className="mb-6 rounded-lg border border-red-200 bg-red-50 p-4 flex items-start gap-3 text-red-800">
            <AlertCircle className="h-5 w-5 flex-shrink-0 mt-0.5" />
            <div>
              <h3 className="text-sm font-semibold">Search Error</h3>
              <p className="text-sm mt-0.5">{error}</p>
            </div>
          </div>
        )}

        {data && !loading && (
          <>
            <div className="flex flex-wrap items-center justify-between text-xs text-gray-500 mb-4">
              <span>
                Showing <strong>{data.totalGroups}</strong> grouped records ({data.totalHits} matching chunks) in{' '}
                <strong>{data.latencyMs}ms</strong> using <strong>{data.mode}</strong> mode
              </span>
              {data.activeIndexVersionNumber && (
                <span>
                  Index v{data.activeIndexVersionNumber} · {data.embeddingModel}
                </span>
              )}
            </div>

            {data.results.length === 0 ? (
              <div className="bg-white rounded-lg border border-gray-200 p-12 text-center">
                <Search className="mx-auto h-10 w-10 text-gray-400" />
                <h3 className="mt-3 text-sm font-semibold text-gray-900">No permitted matching knowledge found</h3>
                <p className="mt-1 text-sm text-gray-500">
                  Try switching to Hybrid mode, broadening language/source filters, or verifying indexing status.
                </p>
              </div>
            ) : (
              <div className="space-y-4">
                {data.results.map((res) => (
                  <SearchResultCard key={res.groupId} result={res} />
                ))}
              </div>
            )}

            {data.totalGroups > data.size && (
              <div className="mt-6 flex items-center justify-between">
                <button
                  type="button"
                  disabled={page === 0 || loading}
                  onClick={() => {
                    const prev = Math.max(0, page - 1);
                    setPage(prev);
                    void runSearch(prev);
                  }}
                  className="px-4 py-2 text-sm border border-gray-300 rounded-md bg-white disabled:opacity-50"
                >
                  Previous
                </button>
                <span className="text-sm text-gray-600">
                  Page {page + 1} of {Math.ceil(data.totalGroups / data.size)}
                </span>
                <button
                  type="button"
                  disabled={(page + 1) * data.size >= data.totalGroups || loading}
                  onClick={() => {
                    const next = page + 1;
                    setPage(next);
                    void runSearch(next);
                  }}
                  className="px-4 py-2 text-sm border border-gray-300 rounded-md bg-white disabled:opacity-50"
                >
                  Next
                </button>
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
}
