import { api } from '../../../services/api';
import type {
  ConnectionTestResult,
  ExportFormat,
  ExportJob,
  ExternalMetadataRecord,
  ExternalReference,
  HarvestJob,
  IiifManifestRecord,
  ImportJob,
  Institution,
  IntegrationAuditEntry,
  IntegrationConnection,
  RepositoryProtocol
} from '../types/interoperability';

export const interoperabilityApi = {
  listInstitutions: () => api.get<Institution[]>('/interoperability/institutions'),

  createInstitution: (payload: {
    organizationId: string;
    name: string;
    institutionType: string;
    description?: string;
    website?: string;
    country?: string;
    publicVisible: boolean;
  }) => api.post<Institution>('/interoperability/institutions', payload),

  listConnections: (organizationId?: string) =>
    api.get<IntegrationConnection[]>('/interoperability/integrations', {
      params: organizationId ? { organizationId } : undefined
    }),

  registerConnection: (payload: {
    institutionId: string;
    organizationId: string;
    connectionName: string;
    protocol: RepositoryProtocol;
    baseUrl: string;
    authenticationType: string;
    credentialSecret?: string;
    metadataFormat: string;
    defaultLanguage?: string;
    allowLocalMock: boolean;
    syncFrequency: string;
  }) => api.post<IntegrationConnection>('/interoperability/integrations', payload),

  testConnection: (connectionId: string) =>
    api.post<ConnectionTestResult>(`/interoperability/integrations/${connectionId}/test`),

  startHarvest: (connectionId: string, setSpec?: string, metadataPrefix?: string) =>
    api.post<HarvestJob>(`/interoperability/integrations/${connectionId}/harvest`, {
      setSpec,
      metadataPrefix
    }),

  listExternalRecords: (connectionId: string) =>
    api.get<ExternalMetadataRecord[]>(`/interoperability/integrations/${connectionId}/external-records`),

  queueImport: (externalRecordId: string, collectionId?: string) =>
    api.post<ImportJob>('/interoperability/imports', { externalRecordId, collectionId }),

  listImports: (organizationId: string) =>
    api.get<ImportJob[]>('/interoperability/imports', { params: { organizationId } }),

  reviewImport: (importId: string, approve: boolean, reviewNotes?: string) =>
    api.post<ImportJob>(`/interoperability/imports/${importId}/review`, { approve, reviewNotes }),

  synchronize: (connectionId: string) =>
    api.post(`/interoperability/integrations/${connectionId}/synchronize`, { syncMode: 'INCREMENTAL' }),

  validateIiifManifest: (payload: {
    organizationId: string;
    manifestUrl: string;
    allowLocalMock: boolean;
  }) => api.post<IiifManifestRecord>('/interoperability/iiif/manifests/validate', payload),

  listIiifManifests: (organizationId: string) =>
    api.get<IiifManifestRecord[]>('/interoperability/iiif/manifests', { params: { organizationId } }),

  listExternalReferences: (organizationId: string) =>
    api.get<ExternalReference[]>('/interoperability/external-references', { params: { organizationId } }),

  createExternalReference: (payload: {
    organizationId: string;
    sourceInstitution: string;
    externalIdentifier: string;
    sourceUrl: string;
    referenceType: string;
    attribution: string;
    rightsStatement?: string;
  }) => api.post<ExternalReference>('/interoperability/external-references', payload),

  createExport: (payload: {
    organizationId: string;
    format: ExportFormat;
    publicOnly: boolean;
  }) => api.post<ExportJob>('/interoperability/exports', payload),

  listExports: (organizationId: string) =>
    api.get<ExportJob[]>('/interoperability/exports', { params: { organizationId } }),

  downloadExportText: (exportId: string) =>
    api.get<string>(`/interoperability/exports/${exportId}/download`, { responseType: 'text' }),

  listAuditLogs: (organizationId: string) =>
    api.get<IntegrationAuditEntry[]>('/interoperability/audit-logs', { params: { organizationId } })
};
