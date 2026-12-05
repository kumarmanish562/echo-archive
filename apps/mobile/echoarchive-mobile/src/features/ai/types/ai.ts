import type { MobileSourceReference } from '../../search/types/search';

export type AnswerStatus =
  | 'SUPPORTED'
  | 'PARTIAL'
  | 'INSUFFICIENT_EVIDENCE'
  | 'CONFLICTING_SOURCES'
  | 'RESTRICTED'
  | 'FAILED';

export type FeedbackRating = 'HELPFUL' | 'PARTIAL' | 'NOT_HELPFUL';

export interface MobileConversation {
  id: string;
  title: string;
  preferredLanguage: string;
  status: string;
  updatedAt: string;
}

export interface MobileCitation {
  id: string;
  citationId: string;
  recordId?: string | null;
  chunkId?: string | null;
  sourceType: string;
  sourceId: string;
  sourceVersion: number;
  title: string;
  languageCode: string;
  sourceReference?: Partial<MobileSourceReference>;
  translatedSource: boolean;
}

export interface MobileClaim {
  id: string;
  claimId: string;
  text: string;
  groundingStatus: 'SUPPORTED' | 'PARTIAL' | 'UNSUPPORTED';
  citationIds: string[];
}

export interface MobileAiAnswer {
  messageId: string;
  conversationId: string;
  questionMessageId?: string;
  role: 'USER' | 'ASSISTANT';
  answer: string;
  responseLanguage: string;
  answerStatus: AnswerStatus;
  translatedAnswer: boolean;
  claims: MobileClaim[];
  citations: MobileCitation[];
  limitations: string[];
  followUpSuggestions: string[];
}

export interface MobileAiMessage {
  id: string;
  role: 'USER' | 'ASSISTANT';
  content: string;
  languageCode: string;
  answerStatus?: AnswerStatus | null;
  translatedAnswer: boolean;
  limitations: string[];
  followUpSuggestions: string[];
}
