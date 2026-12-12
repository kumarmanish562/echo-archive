export function sanitizeSafeHref(rawUrl: string): string | null {
  try {
    const parsed = new URL(rawUrl.trim());
    if (parsed.protocol === 'https:' || parsed.protocol === 'http:') {
      return parsed.toString();
    }
    return null;
  } catch {
    return null;
  }
}

export function formatDataClassificationLabel(level: string): string {
  switch (level) {
    case 'SECRET':
      return 'SECRET · Vault Managed';
    case 'SENSITIVE':
      return 'SENSITIVE · Strict Consent Required';
    case 'RESTRICTED':
      return 'RESTRICTED · Explicit Permission';
    case 'INTERNAL':
      return 'INTERNAL · Organization Members';
    default:
      return 'PUBLIC · Approved Catalog';
  }
}

export function formatDeletionLifecycleLabel(status: string, preservedCount: number): string {
  if (status === 'ANONYMIZED' || status === 'RETAINED') {
    return `${status} (${preservedCount} institutional records preserved)`;
  }
  return status.replace(/_/g, ' ');
}
