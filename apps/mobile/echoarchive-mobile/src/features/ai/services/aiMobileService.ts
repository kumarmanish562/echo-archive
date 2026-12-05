import { authService } from '../../authentication/services/authService';
import type {
  FeedbackRating,
  MobileAiAnswer,
  MobileAiMessage,
  MobileCitation,
  MobileConversation,
} from '../types/ai';
import { filterSafeConversationMetadata } from '../utils/aiMobilePolicy';

const API_BASE_URL = 'http://localhost:8080/api/v1';

// Stores strictly conversation titles/metadata (never offline archive evidence or restricted text)
let cachedConversationHeaders: MobileConversation[] = [];

export const aiMobileService = {
  getCachedConversationHeaders(): MobileConversation[] {
    return cachedConversationHeaders;
  },

  async listConversations(): Promise<MobileConversation[]> {
    const token = await authService.getAccessToken();
    const res = await fetch(`${API_BASE_URL}/ai/conversations`, {
      headers: {
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
    });
    if (!res.ok) {
      throw new Error(`Unable to fetch conversations (${res.status})`);
    }
    const data = (await res.json()) as { conversations: MobileConversation[] };
    cachedConversationHeaders = filterSafeConversationMetadata(data.conversations || []);
    return cachedConversationHeaders;
  },

  async createConversation(title?: string, preferredLanguage = 'en'): Promise<MobileConversation> {
    const token = await authService.getAccessToken();
    const res = await fetch(`${API_BASE_URL}/ai/conversations`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      body: JSON.stringify({ title, preferredLanguage }),
    });
    if (!res.ok) {
      throw new Error(`Unable to create conversation (${res.status})`);
    }
    return (await res.json()) as MobileConversation;
  },

  async getMessages(conversationId: string): Promise<MobileAiMessage[]> {
    const token = await authService.getAccessToken();
    const res = await fetch(`${API_BASE_URL}/ai/conversations/${conversationId}/messages`, {
      headers: {
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
    });
    if (!res.ok) {
      throw new Error(`Unable to load messages (${res.status})`);
    }
    return (await res.json()) as MobileAiMessage[];
  },

  async getMessageDetail(messageId: string): Promise<MobileAiAnswer> {
    const token = await authService.getAccessToken();
    const res = await fetch(`${API_BASE_URL}/ai/messages/${messageId}`, {
      headers: {
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
    });
    if (!res.ok) {
      throw new Error(`Unable to load answer details (${res.status})`);
    }
    return (await res.json()) as MobileAiAnswer;
  },

  /**
   * AI answer generation always requires live backend authorization & RAG validation.
   * No offline generation is performed.
   */
  async askQuestion(params: {
    question: string;
    conversationId?: string | null;
    responseLanguage?: string;
    idempotencyKey?: string;
  }): Promise<MobileAiAnswer> {
    const token = await authService.getAccessToken();
    const url = params.conversationId
      ? `${API_BASE_URL}/ai/conversations/${params.conversationId}/messages`
      : `${API_BASE_URL}/ai/conversations/ask`;

    const res = await fetch(url, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      body: JSON.stringify({
        question: params.question,
        conversationId: params.conversationId || null,
        responseLanguage: params.responseLanguage || 'en',
        retrievalMode: 'HYBRID',
        idempotencyKey: params.idempotencyKey || `mob-${Date.now()}`,
      }),
    });
    if (!res.ok) {
      throw new Error(`AI request failed (${res.status})`);
    }
    return (await res.json()) as MobileAiAnswer;
  },

  /**
   * Always rechecks live backend authorization before opening a cited archive source.
   */
  async resolveAuthorizedCitation(citationId: string): Promise<MobileCitation> {
    const token = await authService.getAccessToken();
    const res = await fetch(`${API_BASE_URL}/ai/citations/${citationId}/source`, {
      headers: {
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
    });
    if (!res.ok) {
      throw new Error(res.status === 403 ? 'Source access has been revoked or restricted' : `Source unavailable (${res.status})`);
    }
    const data = (await res.json()) as { citation: MobileCitation };
    return data.citation;
  },

  async submitFeedback(messageId: string, rating: FeedbackRating): Promise<void> {
    const token = await authService.getAccessToken();
    const res = await fetch(`${API_BASE_URL}/ai/messages/${messageId}/feedback`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      body: JSON.stringify({ rating }),
    });
    if (!res.ok) {
      throw new Error(`Feedback failed (${res.status})`);
    }
  },
};
