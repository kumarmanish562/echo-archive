import type { KnowledgeSourceType, SearchMode, SourceReference } from '../../search/types/search';

export type AnswerStatus =
  | 'SUPPORTED'
  | 'PARTIAL'
  | 'INSUFFICIENT_EVIDENCE'
  | 'CONFLICTING_SOURCES'
  | 'RESTRICTED'
  | 'FAILED';

export type FeedbackRating = 'HELPFUL' | 'PARTIAL' | 'NOT_HELPFUL';

export interface Conversation {
  id: string;
  userId: string;
  organizationId?: string | null;
  title: string;
  status: 'ACTIVE' | 'ARCHIVED' | 'DELETED';
  preferredLanguage: string;
  createdAt: string;
  updatedAt: string;
}

export interface ClaimDto {
  id: string;
  claimId: string;
  text: string;
  groundingStatus: 'SUPPORTED' | 'PARTIAL' | 'UNSUPPORTED';
  citationIds: string[];
  confidence?: number;
}

export interface CitationDto {
  id: string;
  citationId: string;
  recordId?: string | null;
  chunkId?: string | null;
  sourceType: KnowledgeSourceType;
  sourceId: string;
  sourceVersion: number;
  title: string;
  languageCode: string;
  sourceReference?: SourceReference;
  translatedSource: boolean;
}

export interface AnswerAssessment {
  answerStatus: AnswerStatus;
  groundednessScore: number;
  citationPrecision: number;
  citationCoverage: number;
  conflictDetected: boolean;
  rejectedCitationCount: number;
  unsupportedClaimCount: number;
  validationWarnings: string[];
}

export interface AiAnswerResponse {
  messageId: string;
  conversationId: string;
  questionMessageId?: string;
  role: 'USER' | 'ASSISTANT';
  answer: string;
  responseLanguage: string;
  answerStatus: AnswerStatus;
  translatedAnswer: boolean;
  claims: ClaimDto[];
  citations: CitationDto[];
  limitations: string[];
  followUpSuggestions: string[];
  modelProvider?: string;
  modelName?: string;
  promptVersion?: string;
  tokenUsage?: Record<string, unknown>;
  assessment?: AnswerAssessment | null;
  correlationId?: string;
  createdAt: string;
}

export interface AiMessage {
  id: string;
  conversationId: string;
  parentMessageId?: string | null;
  role: 'USER' | 'ASSISTANT';
  content: string;
  languageCode: string;
  answerStatus?: AnswerStatus | null;
  modelProvider?: string | null;
  modelName?: string | null;
  limitations: string[];
  followUpSuggestions: string[];
  translatedAnswer: boolean;
  createdAt: string;
}

export interface AskQuestionPayload {
  question: string;
  conversationId?: string | null;
  responseLanguage?: string;
  retrievalMode?: SearchMode;
  idempotencyKey?: string;
  filters?: {
    languages?: string[];
    verifiedOnly?: boolean;
  };
}

export interface AiHealthStatus {
  enabled: boolean;
  activeProvider: string;
  modelName: string;
  providers: Record<string, boolean>;
}

export interface AiMetrics {
  totalRequests?: number;
  failedRequests?: number;
  insufficientEvidenceCount?: number;
  avgRetrievalDurationMs?: number;
  avgGenerationDurationMs?: number;
  avgValidationDurationMs?: number;
  avgEvidenceCount?: number;
}

export interface AiEvaluationRun {
  id: string;
  datasetVersion: string;
  provider: string;
  modelName: string;
  queryCount: number;
  groundednessScore: number;
  citationPrecision: number;
  citationCoverage: number;
  abstentionAccuracy: number;
  permissionLeakageCount: number;
  avgLatencyMs: number;
  createdAt: string;
}
