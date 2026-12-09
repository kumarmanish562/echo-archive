export interface MobileRecommendationReason {
  type: string;
  description: string;
  weightContribution?: number;
}

export interface MobileRecommendation {
  itemId: string;
  archiveRecordId: string;
  title: string;
  originalLanguage?: string;
  dialect?: string;
  region?: string;
  historicalPeriodName?: string;
  recommendationType: string;
  score: number;
  uncertaintyNote?: string;
  reasons: MobileRecommendationReason[];
  visibility?: string;
}

export interface MobileDiscoveryHome {
  recommendedForYou: MobileRecommendation[];
  crossLanguageDiscoveries: MobileRecommendation[];
  recentlyAddedPublic: MobileRecommendation[];
}

export interface MobilePathwayNode {
  id: string;
  archiveRecordId: string;
  title: string;
  originalLanguage?: string;
  region?: string;
  stepOrder: number;
  note?: string;
}

export interface MobileResearchPathway {
  id: string;
  title: string;
  description?: string;
  visibility: 'PRIVATE' | 'ORGANIZATION' | 'PUBLIC';
  nodes: MobilePathwayNode[];
}
