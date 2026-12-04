export type SearchMode = 'HYBRID' | 'SEMANTIC' | 'KEYWORD';

export interface MobileSourceReference {
  sourceType: string;
  sourceId: string;
  sourceVersion: number;
  archiveRecordId: string | null;
  collectionId: string | null;
  organizationId: string;
  languageCode: string;
  pageNumber: number | null;
  startTimeMs: number | null;
  endTimeMs: number | null;
  deepLinkAnchor: string;
}

export interface MobileMatchedChunk {
  chunkId: string;
  sourceType: string;
  sourceId: string;
  chunkType: string;
  languageCode: string;
  excerpt: string;
  highlightedExcerpt: string;
  score: number;
  sourceReference: MobileSourceReference;
}

export interface MobileGroupedResult {
  groupId: string;
  archiveRecordId: string | null;
  organizationId: string;
  title: string;
  primaryLanguageCode: string;
  topScore: number;
  matchedChunkCount: number;
  provenance?: {
    verificationStatus?: string | null;
    rightsReference?: string | null;
  } | null;
  chunks: MobileMatchedChunk[];
}

export interface MobileSearchResponse {
  query: string;
  mode: SearchMode;
  totalHits: number;
  totalGroups: number;
  latencyMs: number;
  results: MobileGroupedResult[];
}
