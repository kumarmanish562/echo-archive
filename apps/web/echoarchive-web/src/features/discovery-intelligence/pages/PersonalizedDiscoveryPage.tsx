import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { RecommendationCard } from '../components/RecommendationCard';
import { discoveryIntelligenceApi } from '../services/discoveryIntelligenceApi';
import type { DiscoveryHomeResponse, FeedbackType, Recommendation } from '../types/discoveryIntelligence';

export const PersonalizedDiscoveryPage: React.FC = () => {
  const [home, setHome] = useState<DiscoveryHomeResponse | null>(null);
  const [queryText, setQueryText] = useState('');
  const [crossLanguage, setCrossLanguage] = useState(true);
  const [searchResults, setSearchResults] = useState<Recommendation[] | null>(null);
  const [statusMessage, setStatusMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    discoveryIntelligenceApi
      .getHome()
      .then((res) => {
        if (active) setHome(res.data);
      })
      .catch(() => {
        if (active) setError('Unable to load cultural discovery intelligence feed.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  async function handleExploreSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    setStatusMessage(null);
    try {
      const res = await discoveryIntelligenceApi.recommend({
        queryText: queryText.trim() || undefined,
        crossLanguage,
        limit: 12
      });
      setSearchResults(res.data.recommendations);
      if (res.data.emptyStateReason) {
        setStatusMessage(res.data.emptyStateReason);
      }
    } catch {
      setError('Failed to retrieve explainable cultural recommendations.');
    }
  }

  async function handleFeedback(rec: Recommendation, feedbackType: FeedbackType) {
    try {
      await discoveryIntelligenceApi.submitFeedback({
        recommendationItemId: rec.itemId,
        archiveRecordId: rec.archiveRecordId,
        recommendationCategory: rec.recommendationType,
        feedbackType
      });
      setStatusMessage(`Recorded feedback (${feedbackType}) for "${rec.title}".`);
    } catch {
      setError('Could not save feedback.');
    }
  }

  const sections: Array<{ title: string; items: Recommendation[] }> = home
    ? [
        { title: 'Recommended for You', items: home.recommendedForYou },
        { title: 'Cross-Language Discoveries', items: home.crossLanguageDiscoveries },
        { title: 'Regional Connections', items: home.regionalHighlights },
        { title: 'Historical Period Highlights', items: home.historicalHighlights },
        { title: 'Recently Added Public Records', items: home.recentlyAddedPublic }
      ]
    : [];

  return (
    <div className="min-h-screen bg-slate-50 py-8">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 space-y-6">
        <header className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Intelligent Cultural Discovery</h1>
            <p className="text-sm text-slate-600">
              Evidence-backed recommendations and cross-language heritage pathways grounded in verified sources.
            </p>
          </div>
          <nav className="flex flex-wrap gap-2 text-sm">
            <Link to="/discover/pathways" className="px-3 py-1.5 rounded-md bg-indigo-600 text-white font-medium hover:bg-indigo-700">
              Graph & Pathways
            </Link>
            <Link to="/settings/discovery" className="px-3 py-1.5 rounded-md bg-white border border-slate-300 text-slate-700 hover:bg-slate-100">
              Discovery Preferences
            </Link>
            <Link to="/admin/relationships" className="px-3 py-1.5 rounded-md bg-white border border-slate-300 text-slate-700 hover:bg-slate-100">
              Relationship Review
            </Link>
          </nav>
        </header>

        <form onSubmit={handleExploreSubmit} className="bg-white p-4 rounded-xl border border-slate-200 shadow-sm flex flex-wrap items-center gap-3">
          <input
            type="text"
            value={queryText}
            onChange={(e) => setQueryText(e.target.value)}
            placeholder="Explore traditions, oral histories, folk instruments, or dialects..."
            aria-label="Explore cultural themes"
            className="flex-1 min-w-[240px] px-3 py-2 border border-slate-300 rounded-md text-sm"
          />
          <label className="flex items-center gap-2 text-sm text-slate-700">
            <input
              type="checkbox"
              checked={crossLanguage}
              onChange={(e) => setCrossLanguage(e.target.checked)}
            />
            Cross-language & dialect retrieval
          </label>
          <button type="submit" className="px-4 py-2 rounded-md bg-indigo-600 text-white text-sm font-medium hover:bg-indigo-700">
            Discover Connections
          </button>
        </form>

        {error && <div className="p-3 rounded-md bg-red-50 text-red-700 text-sm">{error}</div>}
        {statusMessage && <div className="p-3 rounded-md bg-blue-50 text-blue-800 text-sm">{statusMessage}</div>}

        {loading && <p className="text-sm text-slate-500">Loading authorized recommendations...</p>}

        {searchResults && (
          <section className="space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="text-lg font-semibold text-slate-900">Contextual Exploration Results</h2>
              <button
                type="button"
                onClick={() => setSearchResults(null)}
                className="text-xs text-slate-600 hover:underline"
              >
                Clear results
              </button>
            </div>
            {searchResults.length === 0 ? (
              <p className="text-sm text-slate-500 bg-white p-4 rounded-lg border border-slate-200">
                No authorized cultural heritage records matched your query filters.
              </p>
            ) : (
              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
                {searchResults.map((rec) => (
                  <RecommendationCard key={rec.itemId} recommendation={rec} onFeedback={handleFeedback} />
                ))}
              </div>
            )}
          </section>
        )}

        {!loading &&
          sections.map((section) => (
            <section key={section.title} className="space-y-3">
              <h2 className="text-lg font-semibold text-slate-900">{section.title}</h2>
              {section.items.length === 0 ? (
                <p className="text-sm text-slate-500 bg-white p-4 rounded-lg border border-slate-200">
                  No records available in this section under current permissions or preferences.
                </p>
              ) : (
                <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
                  {section.items.map((rec) => (
                    <RecommendationCard key={rec.itemId} recommendation={rec} onFeedback={handleFeedback} />
                  ))}
                </div>
              )}
            </section>
          ))}
      </div>
    </div>
  );
};
