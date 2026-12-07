import { useState } from 'react';
import type { BoundingBox, GeoJsonFeature, GeoJsonFeatureCollection } from '../types/discovery';
import { formatLocationPrivacyBadge, projectToViewportPercent } from '../utils/discoveryUtils';

interface InteractiveGeoMapProps {
  collection: GeoJsonFeatureCollection | null;
  bbox: BoundingBox;
  selectedRecordId: string | null;
  clusterEnabled: boolean;
  onSelectFeature: (feature: GeoJsonFeature) => void;
  onZoomChange: (nextBbox: BoundingBox) => void;
  onToggleCluster: (next: boolean) => void;
}

export function InteractiveGeoMap({
  collection,
  bbox,
  selectedRecordId,
  clusterEnabled,
  onSelectFeature,
  onZoomChange,
  onToggleCluster
}: InteractiveGeoMapProps) {
  const [accessibleListMode, setAccessibleListMode] = useState(false);
  const features = collection?.features ?? [];
  const redactedCount = Number(collection?.metadata?.redactedFromMapCount ?? 0);

  function zoom(factor: number) {
    const centerLon = (bbox.west + bbox.east) / 2;
    const centerLat = (bbox.south + bbox.north) / 2;
    const halfLon = Math.min(180, Math.max(0.5, ((bbox.east - bbox.west) / 2) * factor));
    const halfLat = Math.min(85, Math.max(0.5, ((bbox.north - bbox.south) / 2) * factor));
    onZoomChange({
      west: Math.max(-180, Number((centerLon - halfLon).toFixed(3))),
      east: Math.min(180, Number((centerLon + halfLon).toFixed(3))),
      south: Math.max(-90, Number((centerLat - halfLat).toFixed(3))),
      north: Math.min(90, Number((centerLat + halfLat).toFixed(3)))
    });
  }

  return (
    <section className="bg-white rounded-lg border border-gray-200 shadow-sm overflow-hidden" aria-label="Cultural Heritage Spatial Map">
      <div className="px-4 py-3 border-b border-gray-200 flex flex-wrap items-center justify-between gap-2 bg-slate-50">
        <div>
          <h2 className="text-sm font-semibold text-gray-900">Geospatial Explorer</h2>
          <p className="text-xs text-gray-500">
            Viewport [{bbox.west.toFixed(1)}, {bbox.south.toFixed(1)}] to [{bbox.east.toFixed(1)}, {bbox.north.toFixed(1)}] • {features.length} visible markers
            {redactedCount > 0 ? ` • ${redactedCount} restricted locations protected` : ''}
          </p>
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => zoom(0.7)}
            className="px-2 py-1 text-xs border border-gray-300 rounded bg-white hover:bg-gray-100"
            aria-label="Zoom in map"
          >
            + Zoom In
          </button>
          <button
            type="button"
            onClick={() => zoom(1.4)}
            className="px-2 py-1 text-xs border border-gray-300 rounded bg-white hover:bg-gray-100"
            aria-label="Zoom out map"
          >
            - Zoom Out
          </button>
          <button
            type="button"
            onClick={() => onToggleCluster(!clusterEnabled)}
            className={`px-2.5 py-1 text-xs rounded border ${
              clusterEnabled ? 'bg-indigo-600 text-white border-indigo-600' : 'bg-white text-gray-700 border-gray-300'
            }`}
          >
            {clusterEnabled ? 'Clustered' : 'Unclustered'}
          </button>
          <button
            type="button"
            onClick={() => setAccessibleListMode(!accessibleListMode)}
            className="px-2.5 py-1 text-xs border border-gray-300 rounded bg-white hover:bg-gray-100"
          >
            {accessibleListMode ? 'Show Map Canvas' : 'Accessible List View'}
          </button>
        </div>
      </div>

      {accessibleListMode ? (
        <div className="p-4 max-h-80 overflow-y-auto divide-y divide-gray-100">
          {features.length === 0 ? (
            <p className="text-sm text-gray-500 py-6 text-center">No authorized mappable locations match your current viewport and filters.</p>
          ) : (
            features.map((f, idx) => {
              const isCluster = Boolean(f.properties.cluster);
              const title = isCluster
                ? `Cluster (${String(f.properties.authorizedRecordCount)} authorized records)`
                : String(f.properties.title ?? 'Archive Record');
              return (
                <button
                  key={`${String(f.properties.recordId ?? idx)}-${idx}`}
                  type="button"
                  onClick={() => onSelectFeature(f)}
                  className="w-full text-left py-2.5 px-2 hover:bg-blue-50 rounded flex items-center justify-between"
                >
                  <div>
                    <div className="text-sm font-medium text-gray-900">{title}</div>
                    <div className="text-xs text-gray-500">
                      {isCluster
                        ? 'Zoom in to inspect individual authorized sites'
                        : `${String(f.properties.locationName ?? '')} • ${formatLocationPrivacyBadge(
                            String(f.properties.locationPrecision ?? 'UNKNOWN'),
                            Boolean(f.properties.coordinatesGeneralized),
                            false
                          )}`}
                    </div>
                  </div>
                  <span className="text-xs text-blue-700 font-medium">Inspect</span>
                </button>
              );
            })
          )}
        </div>
      ) : (
        <div className="relative h-80 bg-gradient-to-br from-sky-50 via-emerald-50 to-amber-50 select-none overflow-hidden">
          <svg className="absolute inset-0 w-full h-full pointer-events-none opacity-40" aria-hidden="true">
            <defs>
              <pattern id="echoGeoGrid" width="48" height="48" patternUnits="userSpaceOnUse">
                <path d="M 48 0 L 0 0 0 48" fill="none" stroke="#94a3b8" strokeWidth="0.7" />
              </pattern>
            </defs>
            <rect width="100%" height="100%" fill="url(#echoGeoGrid)" />
          </svg>

          {features.length === 0 ? (
            <div className="absolute inset-0 flex items-center justify-center px-6 text-center">
              <p className="text-sm text-gray-600 bg-white/90 px-4 py-2 rounded border border-gray-200">
                No authorized map markers in this viewport. Zoom out or clear filters to explore regions.
              </p>
            </div>
          ) : (
            features.map((f, idx) => {
              const coords = Array.isArray(f.geometry.coordinates) ? (f.geometry.coordinates as [number, number]) : null;
              if (!coords || coords.length < 2) return null;
              const { xPct, yPct } = projectToViewportPercent(coords[0], coords[1], bbox);
              const isCluster = Boolean(f.properties.cluster);
              const recId = String(f.properties.recordId ?? '');
              const isSelected = Boolean(selectedRecordId && recId === selectedRecordId);
              const isGeneralized = Boolean(f.properties.coordinatesGeneralized);

              return (
                <button
                  key={`${recId || 'cluster'}-${idx}`}
                  type="button"
                  onClick={() => onSelectFeature(f)}
                  style={{ left: `${xPct}%`, top: `${yPct}%` }}
                  className={`absolute -translate-x-1/2 -translate-y-1/2 transition-transform focus:outline-none focus:ring-2 focus:ring-blue-500 ${
                    isCluster
                      ? 'w-9 h-9 rounded-full bg-indigo-700 text-white text-xs font-bold shadow-md flex items-center justify-center border-2 border-white'
                      : isSelected
                        ? 'px-2.5 py-1 rounded-full bg-amber-600 text-white text-xs font-semibold shadow-lg border-2 border-white scale-110'
                        : isGeneralized
                          ? 'px-2 py-0.5 rounded-full bg-emerald-700/90 text-white text-[11px] font-medium shadow border border-dashed border-white'
                          : 'px-2 py-0.5 rounded-full bg-blue-700 text-white text-[11px] font-medium shadow border border-white'
                  }`}
                  title={isCluster ? `${String(f.properties.authorizedRecordCount)} records` : String(f.properties.title ?? '')}
                >
                  {isCluster ? String(f.properties.authorizedRecordCount ?? '*') : String(f.properties.locationName ?? 'Marker')}
                </button>
              );
            })
          )}

          <div className="absolute bottom-2 left-2 bg-white/90 px-2.5 py-1.5 rounded border border-gray-200 text-[11px] text-gray-700 flex flex-wrap gap-3">
            <span><span className="inline-block w-2.5 h-2.5 rounded-full bg-blue-700 mr-1" />Approved Point</span>
            <span><span className="inline-block w-2.5 h-2.5 rounded-full bg-emerald-700 mr-1" />Generalized Region</span>
            <span><span className="inline-block w-2.5 h-2.5 rounded-full bg-indigo-700 mr-1" />Cluster Count</span>
          </div>
          <div className="absolute bottom-2 right-2 bg-white/85 px-2 py-1 rounded text-[10px] text-gray-500 border border-gray-200">
            Local GeoJSON Vector Canvas (tile-independent fallback active)
          </div>
        </div>
      )}
    </section>
  );
}
