export type SearchMode = 'HYBRID' | 'SEMANTIC' | 'KEYWORD';

export type KnowledgeSourceType =
  | 'ARCHIVE_DESCRIPTION'
  | 'TRANSCRIPTION_SEGMENT'
  | 'TRANSLATION'
  | 'TERMINOLOGY_ENTRY'
  | 'VERIFICATION_ASSESSMENT'
  | 'PDF_DOCUMENT'
  | 'MEDIA_TRANSCRIPT';

export type CulturalSensitivity =
  | 'STANDARD'
  | 'COMMUNITY_ONLY'
  | 'SACRED_RESTRICTED'
  | 'CONFIDENTIAL';

export interface ProvenanceSummary {
  sourceType: string | null;
  sourceName: string | null;
  attributionStatement: string | null;
  rightsReference: string | null;
  verificationStatus: string | null;
  confidence: number | null;
  verifiedAt: string | null;
}

export interface SourceReference {
  sourceType: KnowledgeSourceType;
  sourceId: string;
  sourceVersion: number;
  archiveRecordId: string | null;
  collectionId: string | null;
  organizationId: string;
  languageCode: string;
  pageNumber: number | null;
  startTimeMs: number | null;
  endTimeMs: number | null;
  segmentId: string | null;
  paragraphIndex: number | null;
  speakerLabel: string | null;
  claimId: string | null;
  termId: string | null;
  deepLinkAnchor: string;
}

export interface MatchedChunk {
  chunkId: string;
  sourceType: KnowledgeSourceType;
  sourceId: string;
  sourceVersion: number;
  chunkType: string;
  languageCode: string;
  excerpt: string;
  highlightedExcerpt: string;
  score: number;
  keywordScore: number | null;
  semanticScore: number | null;
  keywordRank: number | null;
  semanticRank: number | null;
  matchedModes: string[];
  sourceReference: SourceReference;
  provenance: ProvenanceSummary | null;
}

export interface GroupedSearchResult {
  groupId: string;
  archiveRecordId: string | null;
  collectionId: string | null;
  organizationId: string;
  categoryId: string | null;
  title: string;
  primaryLanguageCode: string;
  topScore: number;
  matchedChunkCount: number;
  provenance: ProvenanceSummary | null;
  chunks: MatchedChunk[];
}

export interface SearchResponse {
  query: string;
  mode: SearchMode;
  activeIndexVersionId: string | null;
  activeIndexVersionNumber: number | null;
  embeddingModel: string | null;
  totalHits: number;
  totalGroups: number;
  page: number;
  size: number;
  latencyMs: number;
  results: GroupedSearchResult[];
}

export interface SearchFilters {
  query: string;
  mode: SearchMode;
  languageCodes: string[];
  categoryIds: string[];
  collectionIds: string[];
  sourceTypes: KnowledgeSourceType[];
  organizationId?: string;
  verifiedOnly: boolean;
  page: number;
  size: number;
}

export interface ChunkDetail {
  chunkId: string;
  indexVersionId: string;
  sourceType: KnowledgeSourceType;
  sourceId: string;
  sourceVersion: number;
  chunkType: string;
  languageCode: string;
  title: string;
  originalExcerpt: string;
  sourceReference: SourceReference;
  provenance: ProvenanceSummary | null;
}

export interface IndexVersion {
  id: string;
  versionNumber: number;
  indexName: string;
  normalizerVersion: string;
  chunkerVersion: string;
  embeddingProvider: string;
  embeddingModel: string;
  embeddingModelVersion: string;
  embeddingDimension: number;
  status: string;
  documentCount: number;
  chunkCount: number;
  createdAt: string;
  validatedAt: string | null;
  activatedAt: string | null;
}

export interface IndexingJob {
  id: string;
  idempotencyKey: string;
  indexVersionId: string | null;
  jobType: string;
  sourceType: KnowledgeSourceType | null;
  sourceId: string | null;
  organizationId: string | null;
  status: string;
  attemptCount: number;
  totalDocuments: number;
  processedDocuments: number;
  skippedDocuments: number;
  failedDocuments: number;
  errorMessage: string | null;
  createdAt: string;
  completedAt: string | null;
}
