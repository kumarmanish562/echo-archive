export function formatContributionLabel(status: string): string {
  switch (status) {
    case 'APPROVED':
      return 'Approved';
    case 'NEEDS_CLARIFICATION':
      return 'Needs Clarification';
    case 'SUBMITTED':
    case 'UNDER_REVIEW':
      return 'Pending Review';
    case 'REJECTED':
      return 'Rejected';
    default:
      return status;
  }
}

export function buildSubmissionIdempotencyKey(recordId: string, title: string, nonce: string): string {
  const cleanTitle = title.trim().toLowerCase().replace(/[^a-z0-9]+/g, '-').slice(0, 24);
  return `mob-${recordId.slice(0, 8)}-${cleanTitle}-${nonce}`;
}
