import { useState } from 'react';
import type { HistoricalPeriodSummary, TimelineEntry } from '../types/discovery';
import { formatPrecisionBadge } from '../utils/discoveryUtils';

interface TimelineExplorerPanelProps {
  entries: TimelineEntry[];
  periods: HistoricalPeriodSummary[];
  selectedRecordId: string | null;
  onSelectEntry: (entry: TimelineEntry) => void;
  onSelectPeriod: (periodId: string) => void;
}

export function TimelineExplorerPanel({
  entries,
  periods,
  selectedRecordId,
  onSelectEntry,
  onSelectPeriod
}: TimelineExplorerPanelProps) {
  const [viewMode, setViewMode] = useState<'HORIZONTAL' | 'LIST' | 'PERIODS'>('HORIZONTAL');

  return (
    <section className="bg-white rounded-lg border border-gray-200 shadow-sm overflow-hidden" aria-label="Historical Timeline Explorer">
      <div className="px-4 py-3 border-b border-gray-200 flex flex-wrap items-center justify-between gap-2 bg-slate-50">
        <div>
          <h2 className="text-sm font-semibold text-gray-900">Historical Timeline</h2>
          <p className="text-xs text-gray-500">
            {entries.length} authorized events • Preserves exact, approximate, range, and unknown dates separately
          </p>
        </div>
        <div className="flex items-center gap-1.5">
          {(['HORIZONTAL', 'LIST', 'PERIODS'] as const).map((tab) => (
            <button
              key={tab}
              type="button"
              onClick={() => setViewMode(tab)}
              className={`px-2.5 py-1 text-xs rounded border ${
                viewMode === tab ? 'bg-blue-700 text-white border-blue-700' : 'bg-white text-gray-700 border-gray-300'
              }`}
            >
              {tab === 'HORIZONTAL' ? 'Timeline Axis' : tab === 'LIST' ? 'Chronological List' : 'Historical Periods'}
            </button>
          ))}
        </div>
      </div>

      {viewMode === 'PERIODS' ? (
        <div className="p-4 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
          {periods.map((p) => (
            <button
              key={p.historicalPeriodId}
              type="button"
              onClick={() => onSelectPeriod(p.historicalPeriodId)}
              className="text-left p-3 rounded border border-gray-200 hover:border-blue-400 hover:bg-blue-50/40"
            >
              <div className="text-sm font-semibold text-gray-900">{p.name}</div>
              <div className="text-xs text-gray-500 mt-0.5">
                {p.startYear ?? '?'} – {p.endYear ?? 'present'} • {p.datePrecision}
              </div>
              <div className="text-xs text-blue-700 mt-2 font-medium">
                {p.authorizedRecordCount} authorized records • {p.approximateOrUncertainCount} approximate/uncertain
              </div>
            </button>
          ))}
        </div>
      ) : entries.length === 0 ? (
        <p className="text-sm text-gray-500 p-6 text-center">No authorized timeline events match your selected filters.</p>
      ) : viewMode === 'HORIZONTAL' ? (
        <div className="p-4 overflow-x-auto">
          <div className="flex items-stretch gap-3 min-w-max pb-2 border-b-2 border-blue-200">
            {entries.map((entry) => {
              const selected = selectedRecordId === entry.archiveRecordId;
              return (
                <button
                  key={entry.eventId}
                  type="button"
                  onClick={() => onSelectEntry(entry)}
                  className={`w-64 flex-shrink-0 text-left p-3 rounded-lg border transition-colors ${
                    selected ? 'border-amber-500 bg-amber-50' : 'border-gray-200 bg-white hover:border-blue-300'
                  }`}
                >
                  <div className="flex items-center justify-between gap-1 text-[11px]">
                    <span className="font-semibold text-blue-800">{entry.displayDate}</span>
                    <span className="px-1.5 py-0.5 rounded bg-gray-100 text-gray-700">
                      {formatPrecisionBadge(entry.datePrecision)}
                    </span>
                  </div>
                  <div className="text-sm font-medium text-gray-900 mt-1 line-clamp-2">{entry.title}</div>
                  <div className="text-xs text-gray-600 mt-1">{entry.recordTitle}</div>
                  <div className="text-[11px] text-gray-500 mt-2 flex flex-wrap gap-1.5">
                    <span className="px-1.5 py-0.5 rounded bg-slate-100">{entry.dateType}</span>
                    {entry.locationRestricted && <span className="px-1.5 py-0.5 rounded bg-amber-100 text-amber-800">Restricted Place</span>}
                  </div>
                </button>
              );
            })}
          </div>
        </div>
      ) : (
        <div className="divide-y divide-gray-100 max-h-72 overflow-y-auto">
          {entries.map((entry) => (
            <button
              key={entry.eventId}
              type="button"
              onClick={() => onSelectEntry(entry)}
              className={`w-full text-left px-4 py-3 hover:bg-blue-50/40 flex items-center justify-between gap-4 ${
                selectedRecordId === entry.archiveRecordId ? 'bg-amber-50' : ''
              }`}
            >
              <div>
                <div className="text-sm font-medium text-gray-900">
                  {entry.displayDate} — {entry.title}
                </div>
                <div className="text-xs text-gray-500 mt-0.5">
                  Record: {entry.recordTitle} • Type: {entry.dateType} • {formatPrecisionBadge(entry.datePrecision)} • Calendar: {entry.calendarSystem}
                </div>
                {entry.uncertaintyExplanation && (
                  <div className="text-xs text-amber-700 mt-0.5">{entry.uncertaintyExplanation}</div>
                )}
              </div>
              <span className="text-xs text-blue-700 font-medium">Open</span>
            </button>
          ))}
        </div>
      )}
    </section>
  );
}
