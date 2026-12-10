import type { ConnectionHealthStatus, IiifCanvas } from '../types/interoperability';

export function formatConnectionHealthBadge(status: ConnectionHealthStatus): string {
  switch (status) {
    case 'HEALTHY':
      return 'Connected · Healthy';
    case 'DEGRADED':
      return 'Degraded';
    case 'UNHEALTHY':
      return 'Needs Attention';
    case 'DISABLED':
      return 'Disabled';
    default:
      return 'Not Tested';
  }
}

export function validateExternalEndpointUrl(url: string, allowLocalMock: boolean): string | null {
  try {
    const parsed = new URL(url.trim());
    if (parsed.protocol === 'https:') return null;
    if (parsed.protocol === 'http:' && allowLocalMock) return null;
    return 'HTTPS is required for external institutional repositories (except allowlisted local mocks).';
  } catch {
    return 'Enter a valid repository URL.';
  }
}

export function formatIiifDimensions(canvas: Pick<IiifCanvas, 'width' | 'height'>): string {
  if (canvas.width && canvas.height) {
    return `${canvas.width} × ${canvas.height}px`;
  }
  return 'Dimensions unspecified';
}

export function formatImportStatusLabel(status: string, duplicateDetected: boolean): string {
  if (status === 'PENDING_REVIEW' && duplicateDetected) {
    return 'Pending Review (Duplicate Flagged)';
  }
  return status.replace(/_/g, ' ');
}
