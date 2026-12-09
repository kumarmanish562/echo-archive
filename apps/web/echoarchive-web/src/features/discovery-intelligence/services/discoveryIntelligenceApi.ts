import { api } from '../../../services/api';
import type {
  DiscoveryHomeResponse,
  DiscoveryProfile,
  FeedbackType,
  KnowledgeRelationship,
  RankingWeights,
  RecommendationCategory,
  RecommendationResponse,
  RelationshipGraph,
  RelationshipStatus,
  ResearchPathway,
  ResearchPathwaySummary
} from '../types/discoveryIntelligence';

export const discoveryIntelligenceApi = {
  getHome: (contextRecordId?: string) =>
    api.get<DiscoveryHomeResponse>('/discovery-intelligence/home', {
      params: contextRecordId ? { contextRecordId } : undefined
    }),

  recommend: (payload: {
    contextRecordId?: string;
    queryText?: string;
    category?: RecommendationCategory;
    preferredLanguages?: string[];
    preferredRegions?: string[];
    crossLanguage?: boolean;
    limit?: number;
  }) => api.post<RecommendationResponse>('/discovery-intelligence/recommendations', payload),

  submitFeedback: (payload: {
    recommendationItemId?: string;
    archiveRecordId: string;
    recommendationCategory?: RecommendationCategory;
    feedbackType: FeedbackType;
    comment?: string;
  }) => api.post('/discovery-intelligence/feedback', payload),

  getProfile: () => api.get<DiscoveryProfile>('/discovery-intelligence/profile'),

  updateProfile: (payload: Omit<DiscoveryProfile, 'userId' | 'updatedAt'>) =>
    api.put<DiscoveryProfile>('/discovery-intelligence/profile', payload),

  clearProfile: () => api.delete('/discovery-intelligence/profile'),

  exploreGraph: (recordId: string, params?: { depth?: number; region?: string; language?: string }) =>
    api.get<RelationshipGraph>(`/discovery-intelligence/graph/${recordId}`, { params }),

  listRelationships: (status: RelationshipStatus = 'PROPOSED') =>
    api.get<KnowledgeRelationship[]>('/discovery-intelligence/relationships', { params: { status } }),

  reviewRelationship: (
    relationshipId: string,
    payload: {
      decision: 'START_REVIEW' | 'APPROVE' | 'ACTIVATE' | 'REQUEST_EVIDENCE' | 'REJECT' | 'MARK_CONTESTED' | 'DEPRECATE';
      reviewNotes?: string;
    }
  ) => api.post<KnowledgeRelationship>(`/discovery-intelligence/relationships/${relationshipId}/review`, payload),

  listPathways: () => api.get<ResearchPathwaySummary[]>('/discovery-intelligence/pathways'),

  getPathway: (id: string) => api.get<ResearchPathway>(`/discovery-intelligence/pathways/${id}`),

  createPathway: (payload: {
    title: string;
    description?: string;
    rootRecordId?: string;
    visibility: 'PRIVATE' | 'ORGANIZATION' | 'PUBLIC';
    nodes: Array<{ archiveRecordId: string; stepOrder?: number; note?: string }>;
    edges?: Array<{ fromStepOrder: number; toStepOrder: number; relationshipType: string }>;
  }) => api.post<ResearchPathway>('/discovery-intelligence/pathways', payload),

  exportPathwayMarkdown: (id: string) =>
    api.get<string>(`/discovery-intelligence/pathways/${id}/export`, { responseType: 'text' }),

  getAdminWeights: () => api.get<RankingWeights>('/discovery-intelligence/admin/weights'),

  updateAdminWeights: (weights: RankingWeights) =>
    api.put<RankingWeights>('/discovery-intelligence/admin/weights', weights)
};
