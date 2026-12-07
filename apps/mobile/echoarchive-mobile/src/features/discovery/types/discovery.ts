export interface MobileGeoFeature {
  type: 'Feature';
  geometry: { type: string; coordinates: [number, number] | unknown };
  properties: Record<string, unknown>;
}

export interface MobileTimelineEntry {
  eventId: string;
  archiveRecordId: string;
  recordTitle: string;
  title: string;
  dateType: string;
  datePrecision: string;
  displayDate: string;
  calendarSystem: string;
  uncertaintyExplanation?: string | null;
  primaryLocationName?: string | null;
  locationRestricted: boolean;
}

export interface MobileRegion {
  id: string;
  name: string;
  regionType: string;
  countryCode?: string | null;
}

export interface MobileSavedView {
  id: string;
  name: string;
  filterState: Record<string, unknown>;
  viewport: Record<string, unknown>;
}
