import { useState } from 'react';
import type { DimensionCount } from '../types/analytics';
import { formatDimensionCount } from '../utils/analyticsUtils';

interface ChartCardProps {
  title: string;
  subtitle?: string;
  items: DimensionCount[];
  emptyMessage?: string;
}

export function ChartCard({ title, subtitle, items, emptyMessage = 'No data available for selected range.' }: ChartCardProps) {
  const [tableMode, setTableMode] = useState(false);
  const max = Math.max(1, ...items.map((i) => i.count ?? 0));

  return (
    <section className="bg-white rounded-lg border border-gray-200 p-4 shadow-sm">
      <div className="flex items-start justify-between gap-2 mb-3">
        <div>
          <h3 className="text-sm font-semibold text-gray-900">{title}</h3>
          {subtitle && <p className="text-xs text-gray-500">{subtitle}</p>}
        </div>
        <button
          type="button"
          onClick={() => setTableMode(!tableMode)}
          className="px-2 py-1 text-xs border border-gray-300 rounded hover:bg-gray-50"
        >
          {tableMode ? 'Chart View' : 'Accessible Table'}
        </button>
      </div>

      {items.length === 0 ? (
        <p className="text-xs text-gray-500 py-4">{emptyMessage}</p>
      ) : tableMode ? (
        <table className="w-full text-xs text-left border-collapse">
          <thead>
            <tr className="border-b border-gray-200 text-gray-600">
              <th className="py-1.5">Dimension</th>
              <th className="py-1.5 text-right">Count</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {items.map((item) => (
              <tr key={item.dimensionKey}>
                <td className="py-1.5 font-medium text-gray-800">{item.dimensionLabel}</td>
                <td className="py-1.5 text-right text-gray-700">{formatDimensionCount(item)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      ) : (
        <div className="space-y-2.5" role="list" aria-label={title}>
          {items.map((item) => {
            const pct = item.count ? Math.max(4, Math.round((item.count / max) * 100)) : 0;
            return (
              <div key={item.dimensionKey} role="listitem">
                <div className="flex justify-between text-xs mb-1">
                  <span className="font-medium text-gray-800">{item.dimensionLabel}</span>
                  <span className={item.suppressed ? 'text-amber-700 italic' : 'text-gray-600'}>
                    {formatDimensionCount(item)}
                  </span>
                </div>
                <div className="w-full h-2 bg-gray-100 rounded overflow-hidden">
                  {!item.suppressed && (
                    <div className="h-full bg-blue-600 rounded" style={{ width: `${pct}%` }} />
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}
    </section>
  );
}
