import { Link } from 'react-router-dom';
import { BookOpen, Clock, FileText, ShieldCheck, Globe } from 'lucide-react';
import type { GroupedSearchResult } from '../types/search';
import { HighlightedExcerpt } from './HighlightedExcerpt';
import { buildSourceViewerUrl, formatTimestamp } from '../utils/searchFormatting';

interface SearchResultCardProps {
  result: GroupedSearchResult;
}

export function SearchResultCard({ result }: SearchResultCardProps) {
  const verificationStatus = result.provenance?.verificationStatus || 'UNVERIFIED';
  const isVerified = verificationStatus === 'VERIFIED';

  return (
    <article className="bg-white rounded-lg border border-gray-200 shadow-sm p-5 hover:border-blue-300 transition-colors">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h2 className="text-lg font-semibold text-gray-900">{result.title || 'Untitled Archive Item'}</h2>
          <div className="mt-1 flex flex-wrap items-center gap-2 text-xs text-gray-600">
            <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded bg-gray-100 font-medium">
              <Globe className="h-3.5 w-3.5" />
              {result.primaryLanguageCode.toUpperCase()}
            </span>
            <span
              className={`inline-flex items-center gap-1 px-2 py-0.5 rounded font-medium ${
                isVerified ? 'bg-emerald-50 text-emerald-700' : 'bg-gray-100 text-gray-700'
              }`}
            >
              <ShieldCheck className="h-3.5 w-3.5" />
              {verificationStatus}
            </span>
            <span>
              {result.matchedChunkCount} matching {result.matchedChunkCount === 1 ? 'excerpt' : 'excerpts'}
            </span>
          </div>
        </div>
        <span className="text-xs font-mono text-gray-500">
          RRF {result.topScore.toFixed(4)}
        </span>
      </div>

      {result.provenance?.attributionStatement && (
        <p className="mt-2 text-xs text-gray-500">
          Provenance: {result.provenance.attributionStatement}
          {result.provenance.rightsReference ? ` · ${result.provenance.rightsReference}` : ''}
        </p>
      )}

      <div className="mt-4 space-y-3">
        {result.chunks.map((chunk) => {
          const ref = chunk.sourceReference;
          const viewerUrl = buildSourceViewerUrl(chunk);
          return (
            <div key={chunk.chunkId} className="rounded-md bg-gray-50 border border-gray-100 p-3">
              <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-gray-500 mb-1.5">
                <span className="font-medium text-gray-700">
                  {chunk.sourceType.replace(/_/g, ' ')} · v{chunk.sourceVersion}
                </span>
                <div className="flex flex-wrap items-center gap-2">
                  {ref.pageNumber && (
                    <Link
                      to={viewerUrl}
                      className="inline-flex items-center gap-1 px-2 py-0.5 rounded bg-blue-50 text-blue-700 hover:bg-blue-100 font-medium"
                    >
                      <FileText className="h-3.5 w-3.5" />
                      Page {ref.pageNumber}
                    </Link>
                  )}
                  {ref.startTimeMs !== null && ref.startTimeMs !== undefined && (
                    <Link
                      to={viewerUrl}
                      className="inline-flex items-center gap-1 px-2 py-0.5 rounded bg-purple-50 text-purple-700 hover:bg-purple-100 font-medium"
                    >
                      <Clock className="h-3.5 w-3.5" />
                      {formatTimestamp(ref.startTimeMs)}
                      {ref.endTimeMs ? ` - ${formatTimestamp(ref.endTimeMs)}` : ''}
                    </Link>
                  )}
                  <Link
                    to={viewerUrl}
                    className="inline-flex items-center gap-1 text-blue-600 hover:text-blue-800 font-medium"
                  >
                    <BookOpen className="h-3.5 w-3.5" />
                    Open source
                  </Link>
                </div>
              </div>
              <p className="text-sm text-gray-800 leading-relaxed">
                <HighlightedExcerpt text={chunk.highlightedExcerpt || chunk.excerpt} />
              </p>
            </div>
          );
        })}
      </div>
    </article>
  );
}
