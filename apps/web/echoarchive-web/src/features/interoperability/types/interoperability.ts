export type RepositoryProtocol = 'OAI_PMH' | 'IIIF' | 'REST_API' | 'JSON_LD' | 'MANUAL_REFERENCE';
export type ExportFormat = 'DUBLIN_CORE_XML' | 'CSV' | 'JSON' | 'JSON_LD';
export type ConnectionHealthStatus = 'UNKNOWN' | 'HEALTHY' | 'DEGRADED' | 'UNHEALTHY' | 'DISABLED';

export interface Institution {
  id: string;
  organizationId: string;
  name: string;
  institutionType: string;
  description?: string;
  website?: string;
  country?: string;
  publicVisible: boolean;
}

export interface IntegrationConnection {
  id: string;
  institutionId: string;
  organizationId: string;
  connectionName: string;
  protocol: RepositoryProtocol;
  baseUrl: string;
  authenticationType: string;
  credentialConfigured: boolean;
  metadataFormat: string;
  enabled: boolean;
  allowLocalMock: boolean;
  syncFrequency: string;
  healthStatus: ConnectionHealthStatus;
  lastSuccessfulSyncAt?: string;
  lastFailureMessage?: string;
}

export interface ConnectionTestResult {
  connectionId: string;
  reachable: boolean;
  healthStatus: ConnectionHealthStatus;
  repositoryName?: string;
  protocolVersion?: string;
  latencyMs: number;
  message: string;
}

export interface HarvestJob {
  id: string;
  connectionId: string;
  status: string;
  discoveredCount: number;
  processedCount: number;
  failedCount: number;
  resumptionToken?: string;
  lastError?: string;
}

export interface ExternalMetadataRecord {
  id: string;
  connectionId: string;
  externalIdentifier: string;
  metadataFormat: string;
  normalizedMetadata: Record<string, unknown>;
  unknownFields: Record<string, unknown>;
  validationWarnings: string[];
  recordStatus: string;
  duplicateArchiveRecordId?: string;
  rightsStatement?: string;
  attribution?: string;
}

export interface ImportJob {
  id: string;
  externalMetadataRecordId: string;
  organizationId: string;
  status: string;
  duplicateDetected: boolean;
  proposedPayload: Record<string, unknown>;
  importedArchiveRecordId?: string;
  reviewNotes?: string;
}

export interface IiifCanvas {
  id: string;
  label: string;
  imageServiceUrl?: string;
  imageUrl?: string;
  width?: number;
  height?: number;
}

export interface IiifManifestRecord {
  id: string;
  manifestUrl: string;
  iiifVersion: string;
  label: string;
  attribution?: string;
  licenseUrl?: string;
  description?: string;
  canvasCount: number;
  canvases: IiifCanvas[];
}

export interface ExternalReference {
  id: string;
  organizationId: string;
  sourceInstitution: string;
  externalIdentifier: string;
  sourceUrl: string;
  referenceType: string;
  attribution: string;
  rightsStatement?: string;
  accessStatus: string;
}

export interface ExportJob {
  id: string;
  format: ExportFormat;
  status: string;
  recordCount: number;
  expiresAt: string;
  createdAt: string;
}

export interface IntegrationAuditEntry {
  id: string;
  action: string;
  targetType: string;
  createdAt: string;
}
