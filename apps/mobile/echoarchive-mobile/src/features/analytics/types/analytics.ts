export interface MobilePublicAnalytics {
  publicPublishedRecords: number;
  publicCollections: number;
  documentedLanguages: number;
  documentedRegions: number;
  byLanguage: { dimensionKey: string; dimensionLabel: string; count: number | null; suppressed: boolean }[];
}

export interface MobileContributorStats {
  submittedContributions: number;
  approvedContributions: number;
  pendingReviewContributions: number;
  rejectedContributions: number;
  discussionsAndComments: number;
  annotationsCreated: number;
}
