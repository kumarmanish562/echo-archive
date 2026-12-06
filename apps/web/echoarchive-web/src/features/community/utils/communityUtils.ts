import type { AnnotationStatus, ContributionStatus, DiscussionStatus } from '../types/community';

export function formatContributionStatusBadge(status: ContributionStatus): { label: string; className: string } {
  switch (status) {
    case 'APPROVED':
      return { label: 'Approved & Versioned', className: 'bg-emerald-50 text-emerald-700 border-emerald-200' };
    case 'NEEDS_CLARIFICATION':
      return { label: 'Clarification Requested', className: 'bg-amber-50 text-amber-800 border-amber-200' };
    case 'SUBMITTED':
    case 'UNDER_REVIEW':
      return { label: 'In Review', className: 'bg-blue-50 text-blue-700 border-blue-200' };
    case 'REJECTED':
      return { label: 'Rejected', className: 'bg-red-50 text-red-700 border-red-200' };
    case 'WITHDRAWN':
      return { label: 'Withdrawn', className: 'bg-gray-100 text-gray-600 border-gray-200' };
    default:
      return { label: status.replace(/_/g, ' '), className: 'bg-gray-50 text-gray-700 border-gray-200' };
  }
}

export function isAnnotationStale(status: AnnotationStatus, sourceVersion: number, currentRecordVersion?: number): boolean {
  if (status === 'STALE') return true;
  return typeof currentRecordVersion === 'number' && sourceVersion < currentRecordVersion && status === 'OPEN';
}

export function canEditDiscussionStatus(status: DiscussionStatus): boolean {
  return status === 'OPEN' || status === 'ANSWERED';
}

export function formatRecognitionLevel(level?: string): string {
  switch (level) {
    case 'COMMUNITY_EXPERT':
      return 'Community Expert';
    case 'RESEARCH_CONTRIBUTOR':
      return 'Research Contributor';
    case 'ACTIVE_CONTRIBUTOR':
      return 'Active Contributor';
    default:
      return 'New Contributor';
  }
}
