import { api } from '../../../services/api';
import type {
  AiAnswerResponse,
  AiEvaluationRun,
  AiHealthStatus,
  AiMessage,
  AiMetrics,
  AskQuestionPayload,
  CitationDto,
  Conversation,
  FeedbackRating,
} from '../types/ai';

export const aiApi = {
  async listConversations(query?: string): Promise<{ conversations: Conversation[]; total: number }> {
    const res = await api.get<{ conversations: Conversation[]; total: number }>('/ai/conversations', {
      params: query ? { q: query, size: 30 } : { size: 30 },
    });
    return res.data;
  },

  async createConversation(title?: string, preferredLanguage = 'en'): Promise<Conversation> {
    const res = await api.post<Conversation>('/ai/conversations', { title, preferredLanguage });
    return res.data;
  },

  async renameConversation(id: string, title: string): Promise<Conversation> {
    const res = await api.patch<Conversation>(`/ai/conversations/${id}`, { title });
    return res.data;
  },

  async deleteConversation(id: string): Promise<void> {
    await api.delete(`/ai/conversations/${id}`);
  },

  async getMessages(conversationId: string): Promise<AiMessage[]> {
    const res = await api.get<AiMessage[]>(`/ai/conversations/${conversationId}/messages`);
    return res.data;
  },

  async getMessageDetail(messageId: string): Promise<AiAnswerResponse> {
    const res = await api.get<AiAnswerResponse>(`/ai/messages/${messageId}`);
    return res.data;
  },

  async askQuestion(payload: AskQuestionPayload): Promise<AiAnswerResponse> {
    const endpoint = payload.conversationId
      ? `/ai/conversations/${payload.conversationId}/messages`
      : '/ai/conversations/ask';
    const res = await api.post<AiAnswerResponse>(endpoint, payload);
    return res.data;
  },

  async regenerate(messageId: string): Promise<AiAnswerResponse> {
    const res = await api.post<AiAnswerResponse>(`/ai/messages/${messageId}/regenerate`);
    return res.data;
  },

  async getMessageCitations(messageId: string): Promise<CitationDto[]> {
    const res = await api.get<CitationDto[]>(`/ai/messages/${messageId}/citations`);
    return res.data;
  },

  async resolveCitationSource(citationId: string): Promise<{ citation: CitationDto; chunks: unknown[] }> {
    const res = await api.get<{ citation: CitationDto; chunks: unknown[] }>(`/ai/citations/${citationId}/source`);
    return res.data;
  },

  async submitFeedback(messageId: string, rating: FeedbackRating, reason?: string, comment?: string): Promise<void> {
    await api.post(`/ai/messages/${messageId}/feedback`, { rating, reason, comment });
  },

  async getAdminHealth(): Promise<AiHealthStatus> {
    const res = await api.get<AiHealthStatus>('/admin/ai/health');
    return res.data;
  },

  async getAdminMetrics(): Promise<AiMetrics> {
    const res = await api.get<AiMetrics>('/admin/ai/metrics');
    return res.data;
  },

  async getAdminConfig(): Promise<Record<string, unknown>> {
    const res = await api.get<Record<string, unknown>>('/admin/ai/configuration');
    return res.data;
  },

  async listEvaluations(): Promise<AiEvaluationRun[]> {
    const res = await api.get<AiEvaluationRun[]>('/admin/ai/evaluations');
    return res.data;
  },

  async runEvaluation(): Promise<AiEvaluationRun> {
    const res = await api.post<AiEvaluationRun>('/admin/ai/evaluations');
    return res.data;
  },
};
