export interface MobileDiscussion {
  id: string;
  title: string;
  description: string;
  category: string;
  status: string;
  archiveRecordId?: string | null;
}

export interface MobileComment {
  id: string;
  content: string;
  depth: number;
  status: string;
  createdAt: string;
}

export interface MobileContribution {
  id: string;
  title: string;
  contributionType: string;
  status: string;
  baseRecordVersion: number;
  appliedRecordVersion?: number | null;
}

export interface MobileNotification {
  id: string;
  title: string;
  message: string;
  readAt?: string | null;
}
