import { api } from '../../../services/api';
import type {
  ChunkDetail,
  IndexVersion,
  IndexingJob,
  KnowledgeSourceType,
  SearchFilters,
  SearchResponse,
} from '../types/search';

export const searchApi = {
  async search(filters: SearchFilters): Promise<SearchResponse> {
    const response = await api.post<SearchResponse>('/search', {
      query: filters.query,
      mode: filters.mode,
      languageCodes: filters.languageCodes,
      categoryIds: filters.categoryIds,
      collectionIds: filters.collectionIds,
      sourceTypes: filters.sourceTypes,
      organizationId: filters.organizationId || null,
      verifiedOnly: filters.verifiedOnly,
      groupByRecord: true,
      page: filters.page,
      size: filters.size,
    });
    return response.data;
  },

  async getSourceChunks(sourceType: KnowledgeSourceType, sourceId: string): Promise<ChunkDetail[]> {
    const response = await api.get<ChunkDetail[]>(`/search/sources/${sourceType}/${sourceId}`);
    return response.data;
  },

  async getChunk(chunkId: string): Promise<ChunkDetail> {
    const response = await api.get<ChunkDetail>(`/search/chunks/${chunkId}`);
    return response.data;
  },

  async triggerReindex(payload: {
    organizationId?: string;
    autoActivate?: boolean;
    forceReembed?: boolean;
    idempotencyKey?: string;
  }): Promise<IndexingJob> {
    const response = await api.post<IndexingJob>('/search/admin/reindex', payload);
    return response.data;
  },

  async listJobs(organizationId?: string): Promise<IndexingJob[]> {
    const response = await api.get<IndexingJob[]>('/search/admin/jobs', {
      params: organizationId ? { organizationId } : undefined,
    });
    return response.data;
  },

  async listIndexVersions(organizationId?: string): Promise<IndexVersion[]> {
    const response = await api.get<IndexVersion[]>('/search/admin/index-versions', {
      params: organizationId ? { organizationId } : undefined,
    });
    return response.data;
  },

  async activateIndexVersion(versionId: string, organizationId?: string): Promise<IndexVersion> {
    const response = await api.post<IndexVersion>(
      `/search/admin/index-versions/${versionId}/activate`,
      null,
      { params: organizationId ? { organizationId } : undefined }
    );
    return response.data;
  },
};
