import { useEffect, useState } from 'react';
import { Link, useParams, useSearchParams } from 'react-router-dom';
import { ArrowLeft, Clock, FileText, ShieldCheck } from 'lucide-react';
import { searchApi } from '../services/searchApi';
import type { ChunkDetail, KnowledgeSourceType } from '../types/search';

export function SourceViewerPage() {
  const { sourceType, sourceId } = useParams<{ sourceType: KnowledgeSourceType; sourceId: string }>();
  const [searchParams] = useSearchParams();
  const targetPage = searchParams.get('page') ? Number(searchParams.get('page')) : null;
  const targetTimeSec = searchParams.get('t') ? Number(searchParams.get('t')) : null;

  const [chunks, setChunks] = useState<ChunkDetail[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    async function load() {
      if (!sourceType || !sourceId) return;
      setLoading(true);
      setError(null);
      try {
        const res = await searchApi.getSourceChunks(sourceType, sourceId);
        setChunks(res);
      } catch (err: unknown) {
        setError(err instanceof Error ? err.message : 'Unable to load authorized source chunks.');
      } finally {
        setLoading(false);
      }
    }
    void load();
  }, [sourceType, sourceId]);

  const first = chunks[0];

  return (
    <div className="min-h-screen bg-gray-50 py-8">
      <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8">
        <Link to="/search" className="inline-flex items-center gap-1.5 text-sm text-blue-600 hover:text-blue-800 mb-4">
          <ArrowLeft className="h-4 w-4" />
          Back to search
        </Link>

        {loading && <p className="text-sm text-gray-600">Loading authorized source content...</p>}
        {error && (
          <div className="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-800">
            {error}
          </div>
        )}

        {first && (
          <div className="bg-white rounded-lg border border-gray-200 shadow-sm p-6 mb-6">
            <h1 className="text-xl font-bold text-gray-900">{first.title}</h1>
            <div className="mt-2 flex flex-wrap gap-3 text-xs text-gray-600">
              <span>Source: {first.sourceType} ({first.sourceId})</span>
              <span>Version: v{first.sourceVersion}</span>
              <span>Language: {first.languageCode.toUpperCase()}</span>
              {first.provenance?.verificationStatus && (
                <span className="inline-flex items-center gap-1 text-emerald-700 font-medium">
                  <ShieldCheck className="h-3.5 w-3.5" />
                  {first.provenance.verificationStatus}
                </span>
              )}
            </div>
            {targetPage && (
              <div className="mt-3 inline-flex items-center gap-1.5 px-3 py-1.5 rounded bg-blue-50 text-blue-800 text-xs font-medium">
                <FileText className="h-4 w-4" />
                Navigated to PDF Page {targetPage}
              </div>
            )}
            {targetTimeSec !== null && !Number.isNaN(targetTimeSec) && (
              <div className="mt-3 ml-2 inline-flex items-center gap-1.5 px-3 py-1.5 rounded bg-purple-50 text-purple-800 text-xs font-medium">
                <Clock className="h-4 w-4" />
                Audio/Video timestamp anchor: {targetTimeSec}s
              </div>
            )}
          </div>
        )}

        <div className="space-y-3">
          {chunks.map((chunk) => {
            const ref = chunk.sourceReference;
            const isHighlightedPage = targetPage !== null && ref.pageNumber === targetPage;
            const isHighlightedTime =
              targetTimeSec !== null &&
              ref.startTimeMs !== null &&
              Math.floor(ref.startTimeMs / 1000) === targetTimeSec;

            return (
              <div
                key={chunk.chunkId}
                className={`rounded-lg border p-4 bg-white ${
                  isHighlightedPage || isHighlightedTime ? 'border-blue-500 ring-2 ring-blue-100' : 'border-gray-200'
                }`}
              >
                <div className="flex items-center justify-between text-xs text-gray-500 mb-2">
                  <span>{chunk.chunkType}</span>
                  <div className="flex items-center gap-3">
                    {ref.pageNumber && <span>Page {ref.pageNumber}</span>}
                    {ref.startTimeMs !== null && <span>{Math.floor(ref.startTimeMs / 1000)}s</span>}
                    {ref.speakerLabel && <span>Speaker: {ref.speakerLabel}</span>}
                  </div>
                </div>
                <p className="text-sm text-gray-800 whitespace-pre-wrap leading-relaxed">{chunk.originalExcerpt}</p>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}
