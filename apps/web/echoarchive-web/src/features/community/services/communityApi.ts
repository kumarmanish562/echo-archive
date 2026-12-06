import { api } from '../../../services/api';
import type {
  Annotation,
  CommunityNotification,
  CommunityProfile,
  ContributionType,
  Discussion,
  DiscussionCategory,
  DiscussionComment,
  KnowledgeContribution,
  ModerationReportSummary,
  ReviewDecision,
} from '../types/community';

export const communityApi = {
  async getMyProfile(): Promise<CommunityProfile> {
    const res = await api.get<CommunityProfile>('/community/profiles/me');
    return res.data;
  },

  async updateMyProfile(payload: Partial<CommunityProfile>): Promise<CommunityProfile> {
    const res = await api.patch<CommunityProfile>('/community/profiles/me', payload);
    return res.data;
  },

  async listDiscussions(category?: DiscussionCategory): Promise<Discussion[]> {
    const res = await api.get<Discussion[]>('/community/discussions', {
      params: category ? { category } : undefined,
    });
    return res.data;
  },

  async createDiscussion(payload: {
    title: string;
    description: string;
    category: DiscussionCategory;
    archiveRecordId?: string;
    visibility?: string;
  }): Promise<Discussion> {
    const res = await api.post<Discussion>('/community/discussions', payload);
    return res.data;
  },

  async listComments(discussionId: string): Promise<DiscussionComment[]> {
    const res = await api.get<DiscussionComment[]>(`/community/discussions/${discussionId}/comments`);
    return res.data;
  },

  async addComment(discussionId: string, content: string, parentCommentId?: string | null): Promise<DiscussionComment> {
    const res = await api.post<DiscussionComment>(`/community/discussions/${discussionId}/comments`, {
      content,
      parentCommentId: parentCommentId || null,
    });
    return res.data;
  },

  async followDiscussion(discussionId: string): Promise<void> {
    await api.post(`/community/discussions/${discussionId}/follow`);
  },

  async resolveDiscussion(discussionId: string): Promise<Discussion> {
    const res = await api.post<Discussion>(`/community/discussions/${discussionId}/resolve`);
    return res.data;
  },

  async listRecordAnnotations(recordId: string): Promise<Annotation[]> {
    const res = await api.get<Annotation[]>(`/community/records/${recordId}/annotations`);
    return res.data;
  },

  async createAnnotation(payload: {
    archiveRecordId: string;
    targetType: string;
    content: string;
    annotationType: string;
  }): Promise<Annotation> {
    const res = await api.post<Annotation>('/community/annotations', payload);
    return res.data;
  },

  async listContributions(): Promise<KnowledgeContribution[]> {
    const res = await api.get<KnowledgeContribution[]>('/community/contributions');
    return res.data;
  },

  async createContribution(payload: {
    archiveRecordId: string;
    contributionType: ContributionType;
    title: string;
    proposedContent: Record<string, unknown>;
    submitImmediately: boolean;
    idempotencyKey?: string;
  }): Promise<KnowledgeContribution> {
    const res = await api.post<KnowledgeContribution>('/community/contributions', payload);
    return res.data;
  },

  async withdrawContribution(id: string): Promise<KnowledgeContribution> {
    const res = await api.post<KnowledgeContribution>(`/community/contributions/${id}/withdraw`);
    return res.data;
  },

  async listReviewQueue(organizationId: string): Promise<KnowledgeContribution[]> {
    const res = await api.get<KnowledgeContribution[]>('/community/reviews/queue', {
      params: { organizationId },
    });
    return res.data;
  },

  async submitReview(contributionId: string, decision: ReviewDecision, reviewComment: string): Promise<void> {
    await api.post(`/community/contributions/${contributionId}/review`, { decision, reviewComment });
  },

  async submitReport(payload: {
    organizationId?: string;
    targetType: string;
    targetId: string;
    reason: string;
    description?: string;
  }): Promise<ModerationReportSummary> {
    const res = await api.post<ModerationReportSummary>('/community/reports', payload);
    return res.data;
  },

  async listNotifications(): Promise<CommunityNotification[]> {
    const res = await api.get<CommunityNotification[]>('/community/notifications');
    return res.data;
  },

  async markAllNotificationsRead(): Promise<void> {
    await api.patch('/community/notifications/read-all');
  },
};
