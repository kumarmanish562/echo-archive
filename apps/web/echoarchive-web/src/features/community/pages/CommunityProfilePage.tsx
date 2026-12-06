import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, Award, Save } from 'lucide-react';
import { communityApi } from '../services/communityApi';
import type { CommunityProfile } from '../types/community';
import { formatRecognitionLevel } from '../utils/communityUtils';

export function CommunityProfilePage() {
  const [profile, setProfile] = useState<CommunityProfile | null>(null);
  const [displayName, setDisplayName] = useState('');
  const [bio, setBio] = useState('');
  const [visibility, setVisibility] = useState<CommunityProfile['profileVisibility']>('PUBLIC');
  const [savedMsg, setSavedMsg] = useState<string | null>(null);

  useEffect(() => {
    void communityApi.getMyProfile().then((p) => {
      setProfile(p);
      setDisplayName(p.displayName);
      setBio(p.bio || '');
      setVisibility(p.profileVisibility);
    });
  }, []);

  async function handleSave(e: React.FormEvent) {
    e.preventDefault();
    const updated = await communityApi.updateMyProfile({
      displayName,
      bio,
      profileVisibility: visibility,
    });
    setProfile(updated);
    setSavedMsg('Profile preferences updated safely.');
  }

  return (
    <div className="min-h-screen bg-gray-50 p-6">
      <div className="max-w-3xl mx-auto space-y-5">
        <Link to="/community" className="inline-flex items-center gap-1.5 text-sm text-blue-600 hover:underline">
          <ArrowLeft className="h-4 w-4" />
          Back to Community Hub
        </Link>

        <h1 className="text-2xl font-bold text-gray-900">Community Contributor Profile</h1>
        {savedMsg && <div className="rounded bg-emerald-50 border border-emerald-200 p-3 text-xs text-emerald-800">{savedMsg}</div>}

        {profile?.recognition && (
          <div className="bg-white rounded-lg border p-5 flex flex-wrap items-center justify-between gap-4">
            <div className="flex items-center gap-3">
              <Award className="h-6 w-6 text-amber-600" />
              <div>
                <div className="text-sm font-bold text-gray-900">
                  {formatRecognitionLevel(profile.recognition.level)}
                </div>
                <div className="text-xs text-gray-500">
                  Transparent community participation metric (does not grant archive privileges)
                </div>
              </div>
            </div>
            <div className="text-xs text-gray-700 flex gap-4">
              <span>Approved Contributions: <strong>{profile.recognition.approvedContributions}</strong></span>
              <span>Reviews: <strong>{profile.recognition.reviewsCompleted}</strong></span>
              <span>Points: <strong>{profile.recognition.totalPoints}</strong></span>
            </div>
          </div>
        )}

        <form onSubmit={(e) => void handleSave(e)} className="bg-white rounded-lg border p-5 space-y-4">
          <div>
            <label className="block text-xs font-medium text-gray-700 mb-1">Display Name</label>
            <input
              type="text"
              value={displayName}
              onChange={(e) => setDisplayName(e.target.value)}
              className="w-full border border-gray-300 rounded px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-medium text-gray-700 mb-1">Biography & Cultural Focus</label>
            <textarea
              value={bio}
              onChange={(e) => setBio(e.target.value)}
              rows={4}
              className="w-full border border-gray-300 rounded px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-medium text-gray-700 mb-1">Profile Visibility</label>
            <select
              value={visibility}
              onChange={(e) => setVisibility(e.target.value as CommunityProfile['profileVisibility'])}
              className="border border-gray-300 rounded px-3 py-2 text-sm"
            >
              <option value="PUBLIC">Public</option>
              <option value="COMMUNITY">Community Members</option>
              <option value="ORGANIZATION">Organization Only</option>
              <option value="PRIVATE">Private</option>
            </select>
          </div>
          <button
            type="submit"
            className="inline-flex items-center gap-1.5 px-4 py-2 bg-blue-600 text-white rounded text-sm font-medium hover:bg-blue-700"
          >
            <Save className="h-4 w-4" /> Save Profile
          </button>
        </form>
      </div>
    </div>
  );
}
