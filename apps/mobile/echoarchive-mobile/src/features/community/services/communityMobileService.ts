import { authService } from '../../authentication/services/authService';
import type {
  MobileComment,
  MobileContribution,
  MobileDiscussion,
  MobileNotification,
} from '../types/community';

const API_BASE_URL = 'http://localhost:8080/api/v1';

async function authHeaders(): Promise<Record<string, string>> {
  const token = await authService.getAccessToken();
  return {
    'Content-Type': 'application/json',
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
  };
}

export const communityMobileService = {
  async listDiscussions(): Promise<MobileDiscussion[]> {
    const res = await fetch(`${API_BASE_URL}/community/discussions`, { headers: await authHeaders() });
    if (!res.ok) throw new Error(`Unable to fetch discussions (${res.status})`);
    return (await res.json()) as MobileDiscussion[];
  },

  async listComments(discussionId: string): Promise<MobileComment[]> {
    const res = await fetch(`${API_BASE_URL}/community/discussions/${discussionId}/comments`, { headers: await authHeaders() });
    if (!res.ok) throw new Error(`Unable to load comments (${res.status})`);
    return (await res.json()) as MobileComment[];
  },

  async addComment(discussionId: string, content: string): Promise<MobileComment> {
    const res = await fetch(`${API_BASE_URL}/community/discussions/${discussionId}/comments`, {
      method: 'POST',
      headers: await authHeaders(),
      body: JSON.stringify({ content }),
    });
    if (!res.ok) throw new Error(`Failed posting comment (${res.status})`);
    return (await res.json()) as MobileComment;
  },

  async listContributions(): Promise<MobileContribution[]> {
    const res = await fetch(`${API_BASE_URL}/community/contributions`, { headers: await authHeaders() });
    if (!res.ok) throw new Error(`Unable to load contributions (${res.status})`);
    return (await res.json()) as MobileContribution[];
  },

  async submitContribution(params: {
    archiveRecordId: string;
    contributionType: string;
    title: string;
    note: string;
    idempotencyKey: string;
  }): Promise<MobileContribution> {
    const res = await fetch(`${API_BASE_URL}/community/contributions`, {
      method: 'POST',
      headers: await authHeaders(),
      body: JSON.stringify({
        archiveRecordId: params.archiveRecordId,
        contributionType: params.contributionType,
        title: params.title,
        proposedContent: { note: params.note },
        submitImmediately: true,
        idempotencyKey: params.idempotencyKey,
      }),
    });
    if (!res.ok) throw new Error(`Contribution failed (${res.status})`);
    return (await res.json()) as MobileContribution;
  },

  async listNotifications(): Promise<MobileNotification[]> {
    const res = await fetch(`${API_BASE_URL}/community/notifications`, { headers: await authHeaders() });
    if (!res.ok) throw new Error(`Unable to fetch notifications (${res.status})`);
    return (await res.json()) as MobileNotification[];
  },
};
