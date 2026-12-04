import type { MatchedChunk } from '../types/search';

export interface HighlightSegment {
  text: string;
  highlighted: boolean;
}

/**
 * Splits PostgreSQL ts_headline `<mark>...</mark>` output into safe plain-text segments.
 * Any unexpected HTML tags remain literal text so XSS injection cannot execute.
 */
export function parseHighlightedExcerpt(text: string): HighlightSegment[] {
  if (!text) {
    return [];
  }
  return text
    .split(/(<mark>.*?<\/mark>)/g)
    .filter((part) => part.length > 0)
    .map((part) => {
      if (part.startsWith('<mark>') && part.endsWith('</mark>')) {
        return { text: part.slice(6, -7), highlighted: true };
      }
      return { text: part, highlighted: false };
    });
}

export function formatTimestamp(ms: number): string {
  const safeMs = Math.max(0, ms);
  const totalSeconds = Math.floor(safeMs / 1000);
  const mins = Math.floor(totalSeconds / 60);
  const secs = totalSeconds % 60;
  return `${mins}:${secs.toString().padStart(2, '0')}`;
}

export function buildSourceViewerUrl(chunk: MatchedChunk): string {
  const ref = chunk.sourceReference;
  const params = new URLSearchParams();
  if (ref.pageNumber) {
    params.set('page', String(ref.pageNumber));
  }
  if (ref.startTimeMs !== null && ref.startTimeMs !== undefined) {
    params.set('t', String(Math.floor(ref.startTimeMs / 1000)));
  }
  if (ref.archiveRecordId) {
    params.set('recordId', ref.archiveRecordId);
  }
  const query = params.toString();
  return `/search/sources/${ref.sourceType}/${ref.sourceId}${query ? `?${query}` : ''}${ref.deepLinkAnchor || ''}`;
}
