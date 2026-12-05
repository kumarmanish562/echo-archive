import type { AnswerStatus, CitationDto } from '../types/ai';

export function buildCitationSourcePath(citation: CitationDto): string {
  const ref = citation.sourceReference;
  const params = new URLSearchParams();
  if (ref?.pageNumber) {
    params.set('page', String(ref.pageNumber));
  }
  if (ref?.startTimeMs !== null && ref?.startTimeMs !== undefined) {
    params.set('t', String(Math.floor(ref.startTimeMs / 1000)));
  }
  if (citation.recordId) {
    params.set('recordId', citation.recordId);
  }
  const query = params.toString();
  return `/search/sources/${citation.sourceType}/${citation.sourceId}${query ? `?${query}` : ''}${ref?.deepLinkAnchor || ''}`;
}

export function describeAnswerStatus(status?: AnswerStatus | null): { label: string; tone: string } {
  switch (status) {
    case 'SUPPORTED':
      return { label: 'Evidence Grounded', tone: 'bg-emerald-50 text-emerald-700 border-emerald-200' };
    case 'PARTIAL':
      return { label: 'Partially Supported', tone: 'bg-amber-50 text-amber-800 border-amber-200' };
    case 'CONFLICTING_SOURCES':
      return { label: 'Sources Disagree', tone: 'bg-orange-50 text-orange-800 border-orange-200' };
    case 'INSUFFICIENT_EVIDENCE':
      return { label: 'Insufficient Evidence', tone: 'bg-gray-100 text-gray-700 border-gray-300' };
    case 'RESTRICTED':
      return { label: 'Access Restricted', tone: 'bg-red-50 text-red-700 border-red-200' };
    default:
      return { label: 'Assistant', tone: 'bg-blue-50 text-blue-700 border-blue-200' };
  }
}

export function generateIdempotencyKey(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return `req-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
}
