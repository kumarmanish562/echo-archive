import React, { useEffect, useState } from 'react';
import { InteractiveGeoMap } from '../components/InteractiveGeoMap';
import { TimelineExplorerPanel } from '../components/TimelineExplorerPanel';
import { discoveryApi } from '../services/discoveryApi';
import type {
  CombinedDiscoveryResult,
  CulturalRelationship,
  DiscoveryFilterState,
  GeoJsonFeature,
  GeographicNameVariant,
  GeographicRegion,
  HistoricalPeriodSummary,
  RegionSummary,
  SavedDiscoveryView,
  TimelineEntry
} from '../types/discovery';

const DEFAULT_FILTERS: DiscoveryFilterState = {
  searchQuery: '',
  regionId: '',
  languageCode: '',
  historicalPeriodId: '',
  fromYear: '',
  toYear: '',
  dateType: '',
  cluster: false,
  bbox: { west: 68.0, south: 6.0, east: 98.0, north: 37.0 }
};

export function DiscoveryExplorerPage() {
  const [filters, setFilters] = useState<DiscoveryFilterState>(DEFAULT_FILTERS);
  const [data, setData] = useState<CombinedDiscoveryResult | null>(null);
  const [regions, setRegions] = useState<GeographicRegion[]>([]);
  const [periods, setPeriods] = useState<HistoricalPeriodSummary[]>([]);
  const [suggestions, setSuggestions] = useState<GeographicNameVariant[]>([]);
  const [regionSummary, setRegionSummary] = useState<RegionSummary | null>(null);
  const [selectedRecordId, setSelectedRecordId] = useState<string | null>(null);
  const [selectedTitle, setSelectedTitle] = useState<string>('');
  const [relationships, setRelationships] = useState<CulturalRelationship[]>([]);
  const [savedViews, setSavedViews] = useState<SavedDiscoveryView[]>([]);
  const [saveViewName, setSaveViewName] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    void Promise.all([
      discoveryApi.listRegions().then((r) => setRegions(r.data)).catch(() => {}),
      discoveryApi.listPeriods().then((r) => setPeriods(r.data)).catch(() => {}),
      discoveryApi.listSavedViews().then((r) => setSavedViews(r.data)).catch(() => {})
    ]);
  }, []);

  useEffect(() => {
    const timer = setTimeout(() => {
      setLoading(true);
      setError(null);
      discoveryApi
        .explore(filters)
        .then((res) => setData(res.data))
        .catch(() => setError('Unable to load geospatial and timeline discovery results.'))
        .finally(() => setLoading(false));
    }, 200);
    return () => clearTimeout(timer);
  }, [filters]);

  useEffect(() => {
    if (!filters.regionId) {
      setRegionSummary(null);
      return;
    }
    discoveryApi.getRegionSummary(filters.regionId).then((r) => setRegionSummary(r.data)).catch(() => setRegionSummary(null));
  }, [filters.regionId]);

  function handleSelectRecord(recordId: string, title: string) {
    setSelectedRecordId(recordId);
    setSelectedTitle(title);
    discoveryApi
      .getRecordRelationships(recordId)
      .then((res) => setRelationships(res.data))
      .catch(() => setRelationships([]));
  }

  function handleSelectMapFeature(feature: GeoJsonFeature) {
    if (feature.properties.cluster) {
      return;
    }
    const recId = String(feature.properties.recordId ?? '');
    if (recId) {
      handleSelectRecord(recId, String(feature.properties.title ?? 'Archive Record'));
    }
  }

  function handleSelectTimelineEntry(entry: TimelineEntry) {
    handleSelectRecord(entry.archiveRecordId, entry.recordTitle);
  }

  async function handleSaveView(e: React.FormEvent) {
    e.preventDefault();
    if (!saveViewName.trim()) return;
    const res = await discoveryApi.createSavedView(saveViewName.trim(), { ...filters }, { ...filters.bbox });
    setSavedViews([res.data, ...savedViews]);
    setSaveViewName('');
  }

  return (
    <div className="max-w-7xl mx-auto px-4 py-6 space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Cultural Timeline & Geospatial Discovery</h1>
          <p className="text-sm text-gray-600">
            Explore authorized heritage records across regions, historical periods, and documented cultural connections.
          </p>
        </div>
        <button
          type="button"
          onClick={() => {
            setFilters(DEFAULT_FILTERS);
            setSelectedRecordId(null);
            setRelationships([]);
          }}
          className="px-3 py-1.5 text-sm border border-gray-300 rounded-md bg-white hover:bg-gray-50"
        >
          Clear Filters
        </button>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-4 gap-6">
        <aside className="bg-white rounded-lg border border-gray-200 p-4 space-y-4 shadow-sm">
          <div>
            <label htmlFor="discovery-search" className="block text-xs font-semibold text-gray-700 uppercase">Search Heritage</label>
            <input
              id="discovery-search"
              type="search"
              value={filters.searchQuery}
              onChange={(e) => {
                const q = e.target.value;
                setFilters({ ...filters, searchQuery: q });
                if (q.trim().length >= 2) {
                  discoveryApi.searchPlaceSuggestions(q).then((r) => setSuggestions(r.data)).catch(() => setSuggestions([]));
                } else {
                  setSuggestions([]);
                }
              }}
              placeholder="Tradition, place, historical name..."
              className="mt-1 w-full px-3 py-1.5 text-sm border border-gray-300 rounded"
            />
            {suggestions.length > 0 && (
              <ul className="mt-1 border border-gray-200 rounded bg-gray-50 text-xs divide-y">
                {suggestions.map((s) => (
                  <li key={s.id}>
                    <button
                      type="button"
                      onClick={() => {
                        if (s.regionId) {
                          setFilters({ ...filters, regionId: s.regionId, searchQuery: s.name });
                        } else {
                          setFilters({ ...filters, searchQuery: s.name });
                        }
                        setSuggestions([]);
                      }}
                      className="w-full text-left px-2 py-1 hover:bg-blue-50"
                    >
                      {s.name} ({s.nameType})
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </div>

          <div>
            <label htmlFor="region-select" className="block text-xs font-semibold text-gray-700 uppercase">Region</label>
            <select
              id="region-select"
              value={filters.regionId}
              onChange={(e) => setFilters({ ...filters, regionId: e.target.value })}
              className="mt-1 w-full px-2.5 py-1.5 text-sm border border-gray-300 rounded"
            >
              <option value="">All authorized regions</option>
              {regions.map((r) => (
                <option key={r.id} value={r.id}>
                  {r.name} ({r.regionType})
                </option>
              ))}
            </select>
          </div>

          <div>
            <label htmlFor="period-select" className="block text-xs font-semibold text-gray-700 uppercase">Historical Period</label>
            <select
              id="period-select"
              value={filters.historicalPeriodId}
              onChange={(e) => setFilters({ ...filters, historicalPeriodId: e.target.value })}
              className="mt-1 w-full px-2.5 py-1.5 text-sm border border-gray-300 rounded"
            >
              <option value="">All periods</option>
              {periods.map((p) => (
                <option key={p.historicalPeriodId} value={p.historicalPeriodId}>
                  {p.name}
                </option>
              ))}
            </select>
          </div>

          <div className="grid grid-cols-2 gap-2">
            <div>
              <label htmlFor="from-year" className="block text-xs font-semibold text-gray-700 uppercase">From Year</label>
              <input
                id="from-year"
                type="number"
                value={filters.fromYear}
                onChange={(e) => setFilters({ ...filters, fromYear: e.target.value })}
                placeholder="e.g. -300"
                className="mt-1 w-full px-2 py-1 text-sm border border-gray-300 rounded"
              />
            </div>
            <div>
              <label htmlFor="to-year" className="block text-xs font-semibold text-gray-700 uppercase">To Year</label>
              <input
                id="to-year"
                type="number"
                value={filters.toYear}
                onChange={(e) => setFilters({ ...filters, toYear: e.target.value })}
                placeholder="e.g. 1950"
                className="mt-1 w-full px-2 py-1 text-sm border border-gray-300 rounded"
              />
            </div>
          </div>

          <div>
            <label htmlFor="date-type" className="block text-xs font-semibold text-gray-700 uppercase">Date Type</label>
            <select
              id="date-type"
              value={filters.dateType}
              onChange={(e) => setFilters({ ...filters, dateType: e.target.value })}
              className="mt-1 w-full px-2.5 py-1.5 text-sm border border-gray-300 rounded"
            >
              <option value="">All date types</option>
              <option value="EVENT_OCCURRED">Event Occurred</option>
              <option value="PRACTICE_PERIOD">Practice Period</option>
              <option value="ARTIFACT_CREATED">Artifact Created</option>
              <option value="SOURCE_RECORDED">Source Recorded</option>
              <option value="DATE_DOCUMENTED">Date Documented</option>
            </select>
          </div>

          <form onSubmit={handleSaveView} className="pt-2 border-t border-gray-200 space-y-2">
            <label htmlFor="save-view-name" className="block text-xs font-semibold text-gray-700 uppercase">Save Discovery View</label>
            <div className="flex gap-1.5">
              <input
                id="save-view-name"
                type="text"
                value={saveViewName}
                onChange={(e) => setSaveViewName(e.target.value)}
                placeholder="View name"
                className="flex-1 px-2 py-1 text-xs border border-gray-300 rounded"
              />
              <button type="submit" className="px-2.5 py-1 text-xs bg-blue-700 text-white rounded">Save</button>
            </div>
            {savedViews.length > 0 && (
              <ul className="space-y-1 text-xs">
                {savedViews.map((v) => (
                  <li key={v.id} className="flex items-center justify-between gap-1">
                    <button
                      type="button"
                      onClick={() => setFilters({ ...DEFAULT_FILTERS, ...(v.filterState as Partial<DiscoveryFilterState>) })}
                      className="text-blue-700 hover:underline truncate"
                    >
                      {v.name}
                    </button>
                    <button
                      type="button"
                      onClick={() => discoveryApi.deleteSavedView(v.id).then(() => setSavedViews(savedViews.filter((x) => x.id !== v.id)))}
                      className="text-gray-400 hover:text-red-600"
                    >
                      ×
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </form>
        </aside>

        <div className="lg:col-span-3 space-y-6">
          {error && (
            <div className="p-3 rounded border border-red-200 bg-red-50 text-sm text-red-800">{error}</div>
          )}

          {regionSummary && (
            <div className="bg-emerald-50 border border-emerald-200 rounded-lg p-4 flex flex-wrap justify-between gap-3">
              <div>
                <h2 className="text-base font-bold text-emerald-950">{regionSummary.name}</h2>
                <p className="text-xs text-emerald-800">
                  {regionSummary.administrativeLevel}
                  {regionSummary.parentRegionName ? ` • ${regionSummary.parentRegionName}` : ''}
                </p>
              </div>
              <div className="text-xs text-emerald-900 space-y-0.5 text-right">
                <div className="font-semibold">{regionSummary.authorizedRecordCount} authorized records • {regionSummary.authorizedCollectionCount} collections</div>
                <div>Languages: {regionSummary.languages.join(', ') || 'None'}</div>
              </div>
            </div>
          )}

          {loading && (
            <div className="text-xs text-gray-500">Synchronizing authorized map & timeline results...</div>
          )}

          <InteractiveGeoMap
            collection={data?.map ?? null}
            bbox={filters.bbox}
            selectedRecordId={selectedRecordId}
            clusterEnabled={filters.cluster}
            onSelectFeature={handleSelectMapFeature}
            onZoomChange={(nextBbox) => setFilters({ ...filters, bbox: nextBbox })}
            onToggleCluster={(next) => setFilters({ ...filters, cluster: next })}
          />

          <TimelineExplorerPanel
            entries={data?.timeline ?? []}
            periods={periods}
            selectedRecordId={selectedRecordId}
            onSelectEntry={handleSelectTimelineEntry}
            onSelectPeriod={(periodId) => setFilters({ ...filters, historicalPeriodId: periodId })}
          />

          {selectedRecordId && (
            <section className="bg-white rounded-lg border border-gray-200 p-4 shadow-sm">
              <h3 className="text-sm font-semibold text-gray-900">Selected Archive Record: {selectedTitle}</h3>
              <p className="text-xs text-gray-500 mt-0.5">Record ID: {selectedRecordId}</p>
              <div className="mt-3">
                <h4 className="text-xs font-semibold uppercase text-gray-700">Documented Cultural Relationships</h4>
                {relationships.length === 0 ? (
                  <p className="text-xs text-gray-500 mt-1">No verified or pending relationships returned for this record.</p>
                ) : (
                  <ul className="mt-2 space-y-1.5 text-xs">
                    {relationships.map((rel) => (
                      <li key={rel.id} className="p-2 rounded bg-gray-50 border border-gray-200 flex justify-between gap-2">
                        <span>
                          <strong>{rel.relationshipType}</strong> — {rel.targetRecordTitle ?? rel.targetRecordId}
                          {rel.description ? `: ${rel.description}` : ''}
                        </span>
                        <span className="px-1.5 py-0.5 rounded bg-blue-100 text-blue-800">{rel.status}</span>
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            </section>
          )}
        </div>
      </div>
    </div>
  );
}
