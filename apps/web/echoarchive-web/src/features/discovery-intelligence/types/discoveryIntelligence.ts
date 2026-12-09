export type RecommendationCategory =
  | 'PERSONALIZED'
  | 'RELATED_RECORDS'
  | 'SAME_REGION'
  | 'SAME_LANGUAGE'
  | 'SAME_HISTORICAL_PERIOD'
  | 'SAME_CULTURAL_CATEGORY'
  | 'CROSS_LANGUAGE'
  | 'RESEARCH_DISCOVERY'
  | 'RECENTLY_ADDED';

export type FeedbackType =
  | 'RELEVANT'
  | 'PARTIALLY_RELEVANT'
  | 'NOT_RELEVANT'
  | 'WRONG_LANGUAGE'
  | 'DUPLICATE'
  | 'INCORRECT_RELATIONSHIP'
  | 'INSUFFICIENT_EVIDENCE';

export type RelationshipStatus =
  | 'PROPOSED'
  | 'UNDER_REVIEW'
  | 'NEEDS_EVIDENCE'
  | 'APPROVED'
  | 'ACTIVE'
  | 'REJECTED'
  | 'CONTESTED'
  | 'DEPRECATED';

export interface EvidenceRef {
  sourceRecordId?: string;
  sourceType: string;
  sourceReference: string;
  knowledgeDocumentId?: string;
  knowledgeChunkId?: string;
  excerpt?: string;
}

export interface RecommendationReason {
  type: string;
  description: string;
  weightContribution?: number;
}

export interface Recommendation {
  itemId: string;
  archiveRecordId: string;
  collectionId?: string;
  organizationId?: string;
  title: string;
  originalLanguage?: string;
  originalScript?: string;
  dialect?: string;
  availableTranslations: string[];
  translationStatus?: string;
  region?: string;
  historicalPeriodName?: string;
  recommendationType: RecommendationCategory;
  score: number;
  uncertaintyNote?: string;
  reasons: RecommendationReason[];
  evidence: EvidenceRef[];
  naturalLanguageSummary?: string;
}

export interface RecommendationResponse {
  runId: string;
  category: RecommendationCategory;
  personalized: boolean;
  crossLanguage: boolean;
  rankingModelName: string;
  latencyMs: number;
  totalCandidatesEvaluated: number;
  recommendations: Recommendation[];
  emptyStateReason?: string;
}

export interface DiscoveryProfile {
  userId?: string;
  preferredLanguages: string[];
  preferredRegions: string[];
  culturalCategories: string[];
  historicalPeriodIds: string[];
  interests: string[];
  preferredDiscoveryMode: string;
  personalizationEnabled: boolean;
  trackingEnabled: boolean;
  updatedAt?: string;
}

export interface ResearchPathwaySummary {
  id: string;
  ownerUserId: string;
  title: string;
  description?: string;
  rootRecordId?: string;
  visibility: 'PRIVATE' | 'ORGANIZATION' | 'PUBLIC';
  nodeCount: number;
  updatedAt?: string;
}

export interface PathwayNode {
  id: string;
  archiveRecordId: string;
  entityId?: string;
  title: string;
  originalLanguage?: string;
  region?: string;
  historicalPeriodName?: string;
  stepOrder: number;
  note?: string;
}

export interface PathwayEdge {
  id: string;
  sourceNodeId: string;
  targetNodeId: string;
  relationshipId?: string;
  relationshipType: string;
  evidenceReferences: EvidenceRef[];
}

export interface ResearchPathway {
  id: string;
  ownerUserId: string;
  organizationId?: string;
  title: string;
  description?: string;
  rootRecordId?: string;
  visibility: 'PRIVATE' | 'ORGANIZATION' | 'PUBLIC';
  nodes: PathwayNode[];
  edges: PathwayEdge[];
  createdAt?: string;
  updatedAt?: string;
}

export interface GraphNode {
  nodeId: string;
  archiveRecordId: string;
  entityType: string;
  label: string;
  originalLanguage?: string;
  region?: string;
  historicalPeriodName?: string;
  hopDistance: number;
}

export interface GraphEdge {
  relationshipId: string;
  sourceNodeId: string;
  targetNodeId: string;
  relationshipType: string;
  status: RelationshipStatus;
  description?: string;
  evidence: EvidenceRef[];
  provenanceNote?: string;
}

export interface RelationshipGraph {
  rootRecordId: string;
  requestedDepth: number;
  maxDepthEnforced: number;
  truncatedByLimit: boolean;
  provenancePolicyNote: string;
  nodes: GraphNode[];
  edges: GraphEdge[];
}

export interface KnowledgeRelationship {
  id: string;
  sourceRecordId?: string;
  targetRecordId?: string;
  relationshipType: string;
  description?: string;
  status: RelationshipStatus;
  proposalOrigin: 'HUMAN' | 'AI_PROPOSED';
  confidence?: number;
  evidenceAssessment?: string;
  createdBy?: string;
  reviewNotes?: string;
  evidence: Array<{ id: string; sourceRecordId?: string; excerpt?: string }>;
  createdAt?: string;
}

export interface DiscoveryHomeResponse {
  profile: DiscoveryProfile;
  recommendedForYou: Recommendation[];
  relatedToContext: Recommendation[];
  crossLanguageDiscoveries: Recommendation[];
  regionalHighlights: Recommendation[];
  historicalHighlights: Recommendation[];
  recentlyAddedPublic: Recommendation[];
  featuredPathways: ResearchPathwaySummary[];
}

export interface RankingWeights {
  configName: string;
  semanticWeight: number;
  relationshipWeight: number;
  languageWeight: number;
  periodWeight: number;
  categoryWeight: number;
  geographicWeight: number;
  maxSameCollection: number;
  enabled: boolean;
}
