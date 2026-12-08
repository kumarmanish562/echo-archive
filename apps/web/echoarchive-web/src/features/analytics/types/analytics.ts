export interface DimensionCount {
  dimensionKey: string;
  dimensionLabel: string;
  count: number | null;
  suppressed: boolean;
  note: string | null;
}

export interface TimeSeriesPoint {
  periodLabel: string;
  primaryCount: number;
  secondaryCount: number;
}

export interface OrganizationOverviewMetrics {
  organizationId: string;
  period: { from: string; to: string; timezone: string };
  generatedAt: string;
  archive: {
    totalRecords: number;
    publishedRecords: number;
    pendingReviewRecords: number;
    totalCollections: number;
    publicationRate: number | null;
    previousPeriodRecordGrowthPct: number | null;
    byCategory: DimensionCount[];
    createdOverTime: TimeSeriesPoint[];
  };
  media: {
    totalUploadedAssets: number;
    completedJobs: number;
    failedJobs: number;
    humanApprovedResults: number;
    reviewPendingResults: number;
    processingSuccessRate: number | null;
    byMediaType: DimensionCount[];
  };
  languages: {
    distinctLanguages: number;
    distinctDialects: number;
    humanReviewedTranscriptions: number;
    unreviewedMachineTranscriptions: number;
    approvedTranslations: number;
    translationCoverageRate: number | null;
    byLanguage: DimensionCount[];
    byDialect: DimensionCount[];
  };
  geography: {
    coverageDisclaimer: string;
    countriesCovered: number;
    regionsCovered: number;
    restrictedLocationsSuppressed: number;
    documentedCoverageByRegion: DimensionCount[];
  };
  history: {
    recordsWithHistoricalPeriod: number;
    exactDateEvents: number;
    approximateDateEvents: number;
    rangeDateEvents: number;
    unknownDateEvents: number;
    byDatePrecision: DimensionCount[];
  };
  community: {
    activeContributors: number;
    submittedContributions: number;
    approvedContributions: number;
    pendingReviewContributions: number;
    discussionsCreated: number;
    commentsAndAnnotations: number;
    contributionApprovalRate: number | null;
    contributionTrend: TimeSeriesPoint[];
  };
  discovery: {
    keywordSearches: number;
    semanticSearches: number;
    hybridSearches: number;
    zeroResultSearches: number;
    aiQuestionsSubmitted: number;
    citationCoverageRate: number | null;
    citationValidityRate: number | null;
    abstentionRate: number | null;
  };
  research: {
    archiveRecordViews: number;
    distinctRecordsViewed: number;
    sourceDocumentOpenings: number;
    researchSessions: number;
  };
}

export interface PlatformOverviewMetrics {
  generatedAt: string;
  totalOrganizations: number;
  activeOrganizations: number;
  totalArchiveRecords: number;
  publishedArchiveRecords: number;
  totalUploadedAssets: number;
  failedProcessingJobs: number;
  totalSearches: number;
  totalAiQuestions: number;
  aiProviderFailures: number;
  totalCommunityContributions: number;
  totalStorageBytes: number;
  distinctLanguages: number;
  distinctRegions: number;
}

export interface PublicOverviewMetrics {
  generatedAt: string;
  publicPublishedRecords: number;
  publicCollections: number;
  documentedLanguages: number;
  documentedRegions: number;
  byCategory: DimensionCount[];
  byLanguage: DimensionCount[];
  byRegion: DimensionCount[];
  byPeriod: DimensionCount[];
}

export interface ReportJob {
  id: string;
  organizationId: string | null;
  template: string;
  format: 'CSV' | 'PDF';
  status: string;
  rowCount: number;
  createdAt: string;
  expiresAt: string | null;
}

export interface AggregationJob {
  id: string;
  jobType: string;
  periodType: string;
  status: string;
  snapshotsWritten: number;
  createdAt: string;
}
