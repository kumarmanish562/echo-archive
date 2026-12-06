export type DiscussionCategory =
  | 'GENERAL_QUESTION'
  | 'HISTORICAL_CONTEXT'
  | 'TRANSLATION_HELP'
  | 'SOURCE_REQUEST'
  | 'METADATA_CORRECTION'
  | 'CULTURAL_INTERPRETATION'
  | 'RESEARCH_DISCUSSION';

export type DiscussionStatus = 'OPEN' | 'ANSWERED' | 'RESOLVED' | 'CLOSED' | 'HIDDEN' | 'REMOVED';
export type AnnotationStatus = 'OPEN' | 'RESOLVED' | 'STALE' | 'HIDDEN' | 'REMOVED';
export type ContributionType =
  | 'METADATA_CORRECTION'
  | 'CULTURAL_CONTEXT'
  | 'TRANSLATION_SUGGESTION'
  | 'TRANSCRIPTION_CORRECTION'
  | 'SOURCE_ADDITION'
  | 'HISTORICAL_NOTE'
  | 'ALTERNATIVE_INTERPRETATION';
export type ContributionStatus =
  | 'DRAFT'
  | 'SUBMITTED'
  | 'UNDER_REVIEW'
  | 'NEEDS_CLARIFICATION'
  | 'APPROVED'
  | 'REJECTED'
  | 'WITHDRAWN'
  | 'SUPERSEDED'
  | 'CONFLICTING';
export type ReviewDecision = 'APPROVE' | 'REJECT' | 'REQUEST_CLARIFICATION' | 'REFER_TO_EXPERT' | 'MARK_AS_CONFLICTING';

export interface CommunityProfile {
  id: string;
  userId: string;
  displayName: string;
  bio: string;
  languages: string[];
  areasOfInterest: string[];
  expertiseAreas: string[];
  culturalKnowledgeAreas: string[];
  publicAffiliations: string[];
  profileVisibility: 'PUBLIC' | 'COMMUNITY' | 'ORGANIZATION' | 'PRIVATE';
  recognition?: {
    totalPoints: number;
    approvedContributions: number;
    helpfulAnnotations: number;
    resolvedDiscussions: number;
    reviewsCompleted: number;
    level: string;
  };
}

export interface Discussion {
  id: string;
  organizationId?: string | null;
  archiveRecordId?: string | null;
  createdBy: string;
  title: string;
  description: string;
  category: DiscussionCategory;
  status: DiscussionStatus;
  visibility: string;
  lastActivityAt: string;
}

export interface DiscussionComment {
  id: string;
  discussionId: string;
  parentCommentId?: string | null;
  createdBy: string;
  content: string;
  helpfulCount: number;
  depth: number;
  status: string;
  createdAt: string;
}

export interface Annotation {
  id: string;
  organizationId: string;
  archiveRecordId: string;
  sourceVersion: number;
  targetType: string;
  content: string;
  annotationType: string;
  status: AnnotationStatus;
  createdAt: string;
}

export interface KnowledgeContribution {
  id: string;
  organizationId: string;
  archiveRecordId: string;
  contributorId: string;
  contributionType: ContributionType;
  title: string;
  proposedContent: Record<string, unknown>;
  baseRecordVersion: number;
  appliedRecordVersion?: number | null;
  status: ContributionStatus;
  createdAt: string;
}

export interface ModerationReportSummary {
  id: string;
  organizationId?: string | null;
  targetType: string;
  targetId: string;
  reason: string;
  description?: string;
  status: string;
  createdAt: string;
}

export interface CommunityNotification {
  id: string;
  notificationType: string;
  title: string;
  message: string;
  resourceType: string;
  resourceId: string;
  readAt?: string | null;
  createdAt: string;
}
