import { api } from '../../../services/api';

export interface UserDataExportDto {
  id: string;
  status: string;
  recordCount: number;
  expiresAt: string;
  createdAt: string;
  payloadJson: Record<string, unknown>;
}

export interface DeletionRequestDto {
  id: string;
  scope: string;
  lifecycleStatus: string;
  preservedArchiveCount: number;
  anonymizedRecordsCount: number;
  createdAt: string;
}

export const governanceApi = {
  exportMyData: () => api.post<UserDataExportDto>('/governance/privacy/exports'),
  listMyExports: () => api.get<UserDataExportDto[]>('/governance/privacy/exports'),
  submitDeletionRequest: (payload: { organizationId?: string; scope: string; reason: string }) =>
    api.post<DeletionRequestDto>('/governance/privacy/deletions', payload),
  listMyDeletions: () => api.get<DeletionRequestDto[]>('/governance/privacy/deletions'),
  submitRestrictionConcern: (payload: {
    organizationId: string;
    archiveRecordId: string;
    concernSummary: string;
    requestedRestrictionLevel: string;
  }) => api.post('/governance/restrictions', payload)
};
