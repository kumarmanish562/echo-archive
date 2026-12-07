export type GeographicPrecision =
  | 'EXACT_POINT'
  | 'APPROXIMATE_POINT'
  | 'LOCALITY'
  | 'DISTRICT'
  | 'STATE'
  | 'REGION'
  | 'COUNTRY'
  | 'AREA'
  | 'UNKNOWN';

export type LocationVisibility =
  | 'PUBLIC_EXACT'
  | 'PUBLIC_APPROXIMATE'
  | 'ORGANIZATION_ONLY'
  | 'RESTRICTED'
  | 'HIDDEN';

export type DateType =
  | 'EVENT_OCCURRED'
  | 'ARTIFACT_CREATED'
  | 'PRACTICE_PERIOD'
  | 'SOURCE_RECORDED'
  | 'SOURCE_PUBLISHED'
  | 'ARCHIVE_DIGITIZED'
  | 'DATE_DOCUMENTED';

export type DatePrecision =
  | 'EXACT'
  | 'APPROXIMATE'
  | 'BEFORE'
  | 'AFTER'
  | 'RANGE'
  | 'CENTURY'
  | 'DECADE'
  | 'UNKNOWN';

export type ReviewStatus =
  | 'UNREVIEWED'
  | 'UNDER_REVIEW'
  | 'SUPPORTED'
  | 'PARTIALLY_SUPPORTED'
  | 'CONFLICTING'
  | 'REJECTED';

export interface GeoJsonFeature {
  type: 'Feature';
  geometry: {
    type: 'Point' | string;
    coordinates: [number, number] | unknown;
  };
  properties: Record<string, unknown>;
}

export interface GeoJsonFeatureCollection {
  type: 'FeatureCollection';
  features: GeoJsonFeature[];
  metadata?: Record<string, unknown>;
}

export interface GeographicRegion {
  id: string;
  name: string;
  normalizedName: string;
  regionCode: string | null;
  regionType: string;
  parentRegionId: string | null;
  countryCode: string | null;
  centroidLat: number | null;
  centroidLon: number | null;
  historical: boolean;
  validFromYear: number | null;
  validToYear: number | null;
  description: string | null;
}

export interface RegionSummary {
  regionId: string;
  name: string;
  administrativeLevel: string;
  parentRegionId: string | null;
  parentRegionName: string | null;
  countryCode: string | null;
  historical: boolean;
  validFromYear: number | null;
  validToYear: number | null;
  authorizedRecordCount: number;
  authorizedCollectionCount: number;
  availableCategories: string[];
  languages: string[];
  historicalPeriods: string[];
  centroidLon: number | null;
  centroidLat: number | null;
}

export interface GeographicNameVariant {
  id: string;
  locationId: string | null;
  regionId: string | null;
  name: string;
  languageCode: string | null;
  nameType: string;
}

export interface TimelineEntry {
  eventId: string;
  archiveRecordId: string;
  recordTitle: string;
  organizationId: string;
  collectionId: string | null;
  categoryName: string | null;
  languageCode: string | null;
  title: string;
  description: string | null;
  dateType: DateType;
  datePrecision: DatePrecision;
  startYear: number | null;
  endYear: number | null;
  approximateYear: number | null;
  sortYear: number | null;
  calendarSystem: string;
  displayDate: string;
  historicalPeriodId: string | null;
  historicalPeriodName: string | null;
  uncertaintyExplanation: string | null;
  verificationStatus: ReviewStatus;
  inferred: boolean;
  primaryLocationId: string | null;
  primaryLocationName: string | null;
  primaryLocationLon: number | null;
  primaryLocationLat: number | null;
  locationRestricted: boolean;
}

export interface HistoricalPeriodSummary {
  historicalPeriodId: string;
  name: string;
  description: string | null;
  startYear: number | null;
  endYear: number | null;
  datePrecision: string;
  region: string | null;
  authorizedRecordCount: number;
  eventCount: number;
  exactCount: number;
  approximateOrUncertainCount: number;
}

export interface CulturalRelationship {
  id: string;
  sourceRecordId: string;
  sourceRecordTitle: string | null;
  targetRecordId: string;
  targetRecordTitle: string | null;
  relationshipType: string;
  description: string | null;
  status: ReviewStatus;
}

export interface SavedDiscoveryView {
  id: string;
  name: string;
  description: string | null;
  filterState: Record<string, unknown>;
  viewport: Record<string, unknown>;
  updatedAt: string;
}

export interface CombinedDiscoveryResult {
  map: GeoJsonFeatureCollection;
  timeline: TimelineEntry[];
  searchMatchedRecordCount: number | null;
}

export interface BoundingBox {
  west: number;
  south: number;
  east: number;
  north: number;
}

export interface DiscoveryFilterState {
  searchQuery: string;
  regionId: string;
  languageCode: string;
  historicalPeriodId: string;
  fromYear: string;
  toYear: string;
  dateType: string;
  cluster: boolean;
  bbox: BoundingBox;
}
