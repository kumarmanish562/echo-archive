import type { AnswerStatus, MobileCitation, MobileConversation } from '../types/ai';

export function describeMobileAnswerStatus(status?: AnswerStatus | null): string {
  switch (status) {
    case 'SUPPORTED':
      return 'Grounded in Archive';
    case 'PARTIAL':
      return 'Partially Supported';
    case 'CONFLICTING_SOURCES':
      return 'Sources Disagree';
    case 'INSUFFICIENT_EVIDENCE':
      return 'Insufficient Evidence';
    case 'RESTRICTED':
      return 'Access Restricted';
    default:
      return 'Assistant';
  }
}

/**
 * Only non-deleted active conversation titles may be cached locally for quick navigation.
 * Sensitive evidence text is NEVER cached offline on mobile.
 */
export function filterSafeConversationMetadata(items: MobileConversation[]): MobileConversation[] {
  return items
    .filter((c) => c.status !== 'DELETED')
    .map((c) => ({
      id: c.id,
      title: c.title,
      preferredLanguage: c.preferredLanguage,
      status: c.status,
      updatedAt: c.updatedAt,
    }));
}

export function extractCitationNavParams(citation: MobileCitation) {
  return {
    citationId: citation.id,
    sourceType: citation.sourceType,
    sourceId: citation.sourceId,
    title: citation.title,
    pageNumber: citation.sourceReference?.pageNumber,
    startTimeMs: citation.sourceReference?.startTimeMs,
  };
}
