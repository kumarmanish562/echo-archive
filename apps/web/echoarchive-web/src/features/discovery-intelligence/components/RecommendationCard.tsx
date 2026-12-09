import React from 'react';
import { Link } from 'react-router-dom';
import type { FeedbackType, Recommendation } from '../types/discoveryIntelligence';
import { formatLanguageBadge, formatScorePercent, formatUncertaintyNotice } from '../utils/discoveryIntelligenceUtils';

interface Props {
  recommendation: Recommendation;
  onFeedback: (rec: Recommendation, feedbackType: FeedbackType) => void;
}

export const RecommendationCard: React.FC<Props> = ({ recommendation, onFeedback }) => {
  return (
    <article className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm flex flex-col justify-between gap-3">
      <div>
        <div className="flex items-start justify-between gap-2">
          <h3 className="text-base font-semibold text-slate-900">{recommendation.title}</h3>
          <span className="text-xs font-mono px-2 py-0.5 rounded bg-indigo-50 text-indigo-700">
            {formatScorePercent(recommendation.score)}
          </span>
        </div>

        <div className="mt-2 flex flex-wrap gap-1.5 text-xs">
          <span className="px-2 py-0.5 rounded bg-emerald-50 text-emerald-800">
            {formatLanguageBadge(recommendation)}
          </span>
          {recommendation.region && (
            <span className="px-2 py-0.5 rounded bg-amber-50 text-amber-800">{recommendation.region}</span>
          )}
          {recommendation.historicalPeriodName && (
            <span className="px-2 py-0.5 rounded bg-slate-100 text-slate-700">
              {recommendation.historicalPeriodName}
            </span>
          )}
          {recommendation.availableTranslations.length > 0 && (
            <span className="px-2 py-0.5 rounded bg-blue-50 text-blue-700">
              Translations: {recommendation.availableTranslations.join(', ')}
            </span>
          )}
        </div>

        <div className="mt-3">
          <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Why Recommended</p>
          <ul className="mt-1 space-y-1 text-xs text-slate-700 list-disc list-inside">
            {recommendation.reasons.map((reason, idx) => (
              <li key={`${reason.type}-${idx}`}>
                <span className="font-medium">{reason.type}:</span> {reason.description}
              </li>
            ))}
          </ul>
        </div>

        <p className="mt-2 text-xs text-slate-500 italic">{formatUncertaintyNotice(recommendation)}</p>
      </div>

      <div className="pt-2 border-t border-slate-100 flex flex-wrap items-center justify-between gap-2">
        <div className="flex gap-2 text-xs">
          <Link
            to={`/discover/pathways?recordId=${recommendation.archiveRecordId}`}
            className="text-indigo-700 hover:underline font-medium"
          >
            Explore Connections
          </Link>
          <Link
            to={`/search?q=${encodeURIComponent(recommendation.title)}`}
            className="text-slate-600 hover:underline"
          >
            Open Record Context
          </Link>
        </div>

        <div className="flex items-center gap-1">
          <button
            type="button"
            onClick={() => onFeedback(recommendation, 'RELEVANT')}
            className="text-xs px-2 py-1 rounded border border-emerald-200 text-emerald-700 hover:bg-emerald-50"
          >
            Relevant
          </button>
          <button
            type="button"
            onClick={() => onFeedback(recommendation, 'NOT_RELEVANT')}
            className="text-xs px-2 py-1 rounded border border-slate-200 text-slate-600 hover:bg-slate-50"
          >
            Not Relevant
          </button>
        </div>
      </div>
    </article>
  );
};
