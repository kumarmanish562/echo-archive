import { Link } from 'react-router-dom';
import { BookOpen, Clock, FileText, Globe, ShieldCheck } from 'lucide-react';
import type { CitationDto } from '../types/ai';
import { buildCitationSourcePath } from '../utils/citationUtils';
import { formatTimestamp } from '../../search/utils/searchFormatting';

interface CitationPanelProps {
  citations: CitationDto[];
}

export function CitationPanel({ citations }: CitationPanelProps) {
  if (!citations || citations.length === 0) {
    return (
      <div className="rounded-lg border border-gray-200 bg-gray-50 p-4 text-xs text-gray-500">
        No source citations attached to this response.
      </div>
    );
  }

  return (
    <aside aria-label="Validated Citations" className="space-y-3">
      <div className="flex items-center justify-between">
        <h3 className="text-xs font-semibold uppercase tracking-wide text-gray-600 flex items-center gap-1.5">
          <ShieldCheck className="h-4 w-4 text-emerald-600" />
          Validated Sources ({citations.length})
        </h3>
      </div>

      {citations.map((cit) => {
        const ref = cit.sourceReference;
        const sourceUrl = buildCitationSourcePath(cit);
        return (
          <div key={cit.id || cit.citationId} className="rounded-lg border border-gray-200 bg-white p-3 text-xs space-y-1.5 shadow-sm">
            <div className="flex items-start justify-between gap-2">
              <span className="inline-flex items-center px-1.5 py-0.5 rounded bg-blue-50 text-blue-700 font-mono text-[11px]">
                {cit.citationId}
              </span>
              <span className="inline-flex items-center gap-1 text-gray-500">
                <Globe className="h-3 w-3" />
                {cit.languageCode.toUpperCase()}
              </span>
            </div>

            <div className="font-semibold text-gray-900 text-sm">
              {cit.title || 'Untitled Archive Source'}
            </div>

            <div className="text-gray-500 flex flex-wrap items-center gap-2">
              <span>{cit.sourceType.replace(/_/g, ' ')}</span>
              <span>· v{cit.sourceVersion}</span>
              {cit.translatedSource && (
                <span className="px-1.5 py-0.5 rounded bg-purple-50 text-purple-700 font-medium">
                  Translated Source
                </span>
              )}
            </div>

            <div className="pt-1 flex flex-wrap items-center gap-2">
              {ref?.pageNumber && (
                <Link
                  to={sourceUrl}
                  className="inline-flex items-center gap-1 px-2 py-1 rounded bg-blue-50 text-blue-700 hover:bg-blue-100 font-medium"
                >
                  <FileText className="h-3.5 w-3.5" />
                  Page {ref.pageNumber}
                </Link>
              )}
              {ref?.startTimeMs !== null && ref?.startTimeMs !== undefined && (
                <Link
                  to={sourceUrl}
                  className="inline-flex items-center gap-1 px-2 py-1 rounded bg-indigo-50 text-indigo-700 hover:bg-indigo-100 font-medium"
                >
                  <Clock className="h-3.5 w-3.5" />
                  {formatTimestamp(ref.startTimeMs)}
                </Link>
              )}
              <Link
                to={sourceUrl}
                className="inline-flex items-center gap-1 px-2 py-1 rounded border border-gray-200 text-gray-700 hover:bg-gray-50 font-medium"
              >
                <BookOpen className="h-3.5 w-3.5" />
                Open Source
              </Link>
            </div>
          </div>
        );
      })}
    </aside>
  );
}
