interface MetricCardProps {
  title: string;
  value: string | number;
  subtitle?: string;
  definition?: string;
}

export function MetricCard({ title, value, subtitle, definition }: MetricCardProps) {
  return (
    <div className="bg-white rounded-lg border border-gray-200 p-4 shadow-sm">
      <div className="text-xs font-semibold uppercase tracking-wide text-gray-500">{title}</div>
      <div className="mt-1 text-2xl font-bold text-gray-900">{value}</div>
      {subtitle && <div className="mt-1 text-xs text-blue-700 font-medium">{subtitle}</div>}
      {definition && <p className="mt-2 text-[11px] text-gray-500">{definition}</p>}
    </div>
  );
}
