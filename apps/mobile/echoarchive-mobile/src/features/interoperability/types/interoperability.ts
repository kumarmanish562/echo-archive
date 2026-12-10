export interface MobileConnection {
  id: string;
  organizationId: string;
  connectionName: string;
  protocol: string;
  healthStatus: string;
  enabled: boolean;
}

export interface MobileImportItem {
  id: string;
  organizationId: string;
  status: string;
  duplicateDetected: boolean;
  proposedPayload: Record<string, unknown>;
}

export interface MobileIiifManifest {
  id: string;
  label: string;
  iiifVersion: string;
  attribution?: string;
  licenseUrl?: string;
  canvases: Array<{ id: string; label: string; imageUrl?: string }>;
}
