import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { discoveryIntelligenceApi } from '../services/discoveryIntelligenceApi';
import type { DiscoveryProfile } from '../types/discoveryIntelligence';
import { hasDisallowedSensitiveInterest } from '../utils/discoveryIntelligenceUtils';

export const DiscoveryPreferencesPage: React.FC = () => {
  const [languages, setLanguages] = useState('hi, hne, en');
  const [regions, setRegions] = useState('Bastar, Raipur');
  const [categories, setCategories] = useState('FOLK_MUSIC, ORAL_HISTORY');
  const [interests, setInterests] = useState('HARVEST_SONGS, TRADITIONAL_INSTRUMENTS');
  const [personalizationEnabled, setPersonalizationEnabled] = useState(false);
  const [trackingEnabled, setTrackingEnabled] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    discoveryIntelligenceApi
      .getProfile()
      .then((res) => applyProfile(res.data))
      .catch(() => undefined);
  }, []);

  function applyProfile(profile: DiscoveryProfile) {
    setLanguages(profile.preferredLanguages.join(', '));
    setRegions(profile.preferredRegions.join(', '));
    setCategories(profile.culturalCategories.join(', '));
    setInterests(profile.interests.join(', '));
    setPersonalizationEnabled(profile.personalizationEnabled);
    setTrackingEnabled(profile.trackingEnabled);
  }

  function parseCsv(raw: string): string[] {
    return raw
      .split(',')
      .map((s) => s.trim())
      .filter((s) => s.length > 0);
  }

  async function handleSave(e: React.FormEvent) {
    e.preventDefault();
    setNotice(null);
    setError(null);
    const interestList = parseCsv(interests);
    if (hasDisallowedSensitiveInterest(interestList)) {
      setError('Sensitive personal demographic tags are disallowed in discovery interests.');
      return;
    }
    try {
      const updated = await discoveryIntelligenceApi.updateProfile({
        preferredLanguages: parseCsv(languages),
        preferredRegions: parseCsv(regions),
        culturalCategories: parseCsv(categories),
        historicalPeriodIds: [],
        interests: interestList,
        preferredDiscoveryMode: 'HYBRID',
        personalizationEnabled,
        trackingEnabled
      });
      applyProfile(updated.data);
      setNotice('Discovery preferences saved.');
    } catch {
      setError('Failed to save discovery preferences.');
    }
  }

  async function handleClearAll() {
    setNotice(null);
    setError(null);
    try {
      await discoveryIntelligenceApi.clearProfile();
      setLanguages('');
      setRegions('');
      setCategories('');
      setInterests('');
      setPersonalizationEnabled(false);
      setTrackingEnabled(false);
      setNotice('Cleared all stored personalization preferences.');
    } catch {
      setError('Could not clear preferences.');
    }
  }

  return (
    <div className="min-h-screen bg-slate-50 py-8">
      <div className="max-w-3xl mx-auto px-4 space-y-6">
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Discovery Preferences</h1>
            <p className="text-sm text-slate-600">
              Control your heritage research interests, preferred languages, and optional personalization.
            </p>
          </div>
          <Link to="/discover" className="text-sm text-indigo-700 hover:underline">
            ← Back to Discovery Home
          </Link>
        </div>

        <form onSubmit={handleSave} className="bg-white p-6 rounded-xl border border-slate-200 space-y-4">
          {error && <div className="p-3 bg-red-50 text-red-700 text-sm rounded">{error}</div>}
          {notice && <div className="p-3 bg-emerald-50 text-emerald-800 text-sm rounded">{notice}</div>}

          <div>
            <label className="block text-sm font-medium text-slate-700">Preferred Languages / Dialects (comma-separated)</label>
            <input
              type="text"
              value={languages}
              onChange={(e) => setLanguages(e.target.value)}
              className="mt-1 w-full px-3 py-2 border border-slate-300 rounded-md text-sm"
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-slate-700">Preferred Regions</label>
            <input
              type="text"
              value={regions}
              onChange={(e) => setRegions(e.target.value)}
              className="mt-1 w-full px-3 py-2 border border-slate-300 rounded-md text-sm"
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-slate-700">Cultural Categories</label>
            <input
              type="text"
              value={categories}
              onChange={(e) => setCategories(e.target.value)}
              className="mt-1 w-full px-3 py-2 border border-slate-300 rounded-md text-sm"
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-slate-700">Research Topics</label>
            <input
              type="text"
              value={interests}
              onChange={(e) => setInterests(e.target.value)}
              className="mt-1 w-full px-3 py-2 border border-slate-300 rounded-md text-sm"
            />
          </div>

          <div className="space-y-2 pt-2">
            <label className="flex items-center gap-2 text-sm text-slate-800">
              <input
                type="checkbox"
                checked={personalizationEnabled}
                onChange={(e) => setPersonalizationEnabled(e.target.checked)}
              />
              Enable personalized cultural heritage recommendations
            </label>
            <label className="flex items-center gap-2 text-sm text-slate-800">
              <input
                type="checkbox"
                checked={trackingEnabled}
                onChange={(e) => setTrackingEnabled(e.target.checked)}
              />
              Allow discovery activity to refine authorized topic suggestions
            </label>
          </div>

          <div className="flex flex-wrap justify-between gap-3 pt-4 border-t border-slate-100">
            <button
              type="button"
              onClick={handleClearAll}
              className="px-4 py-2 text-sm rounded-md border border-red-300 text-red-700 hover:bg-red-50"
            >
              Clear All Preferences
            </button>
            <button
              type="submit"
              className="px-4 py-2 text-sm rounded-md bg-indigo-600 text-white font-medium hover:bg-indigo-700"
            >
              Save Preferences
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
