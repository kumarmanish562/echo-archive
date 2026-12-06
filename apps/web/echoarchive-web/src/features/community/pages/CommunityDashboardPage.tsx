import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Bell, CheckCheck, FileEdit, MessageSquare, ShieldCheck, UserCheck } from 'lucide-react';
import { communityApi } from '../services/communityApi';
import type { CommunityNotification, Discussion, KnowledgeContribution } from '../types/community';
import { formatContributionStatusBadge } from '../utils/communityUtils';

export function CommunityDashboardPage() {
  const [discussions, setDiscussions] = useState<Discussion[]>([]);
  const [contributions, setContributions] = useState<KnowledgeContribution[]>([]);
  const [notifications, setNotifications] = useState<CommunityNotification[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  async function loadDashboard() {
    setLoading(true);
    setError(null);
    try {
      const [disc, contrib, notifs] = await Promise.all([
        communityApi.listDiscussions(),
        communityApi.listContributions(),
        communityApi.listNotifications(),
      ]);
      setDiscussions(disc);
      setContributions(contrib);
      setNotifications(notifs);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Unable to load community dashboard');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void loadDashboard();
  }, []);

  async function handleMarkAllRead() {
    await communityApi.markAllNotificationsRead();
    await loadDashboard();
  }

  const unreadCount = notifications.filter((n) => !n.readAt).length;

  return (
    <div className="min-h-screen bg-gray-50 p-6">
      <div className="max-w-7xl mx-auto space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="text-2xl font-bold text-gray-900">Community Collaboration Hub</h1>
            <p className="text-sm text-gray-600 mt-1">
              Discuss cultural heritage, annotate records, and propose verified knowledge improvements.
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-3 text-sm">
            <Link to="/community/discussions" className="px-3 py-2 bg-blue-600 text-white rounded-md font-medium hover:bg-blue-700">
              Discussions & Annotations
            </Link>
            <Link to="/community/contributions" className="px-3 py-2 bg-white border border-gray-300 rounded-md text-gray-700 hover:bg-gray-50">
              Contributions & Review Queue
            </Link>
            <Link to="/community/profile" className="px-3 py-2 bg-white border border-gray-300 rounded-md text-gray-700 hover:bg-gray-50">
              My Profile
            </Link>
          </div>
        </div>

        {error && (
          <div className="rounded-md bg-red-50 border border-red-200 p-4 text-sm text-red-800">{error}</div>
        )}

        {loading ? (
          <div className="bg-white rounded-lg border p-8 text-center text-sm text-gray-500">Loading collaboration feed...</div>
        ) : (
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
            <section className="bg-white rounded-lg border border-gray-200 p-5 space-y-3">
              <div className="flex items-center justify-between">
                <h2 className="font-semibold text-gray-900 flex items-center gap-2">
                  <MessageSquare className="h-4 w-4 text-blue-600" />
                  Recent Discussions
                </h2>
                <Link to="/community/discussions" className="text-xs text-blue-600 hover:underline">Explore all</Link>
              </div>
              {discussions.length === 0 ? (
                <p className="text-xs text-gray-500">No active discussions yet.</p>
              ) : (
                <ul className="space-y-2.5">
                  {discussions.slice(0, 5).map((d) => (
                    <li key={d.id} className="border-b pb-2 last:border-none">
                      <Link to={`/community/discussions?id=${d.id}`} className="text-sm font-medium text-gray-900 hover:text-blue-700">
                        {d.title}
                      </Link>
                      <div className="text-xs text-gray-500 mt-0.5">
                        {d.category.replace(/_/g, ' ')} · {d.status}
                      </div>
                    </li>
                  ))}
                </ul>
              )}
            </section>

            <section className="bg-white rounded-lg border border-gray-200 p-5 space-y-3">
              <div className="flex items-center justify-between">
                <h2 className="font-semibold text-gray-900 flex items-center gap-2">
                  <FileEdit className="h-4 w-4 text-emerald-600" />
                  Knowledge Contributions
                </h2>
                <Link to="/community/contributions" className="text-xs text-blue-600 hover:underline">Workspace</Link>
              </div>
              {contributions.length === 0 ? (
                <p className="text-xs text-gray-500">No proposals submitted yet.</p>
              ) : (
                <ul className="space-y-2.5">
                  {contributions.slice(0, 5).map((c) => {
                    const badge = formatContributionStatusBadge(c.status);
                    return (
                      <li key={c.id} className="border-b pb-2 last:border-none">
                        <div className="text-sm font-medium text-gray-900">{c.title}</div>
                        <div className="mt-1 flex items-center gap-2 text-xs">
                          <span className={`px-2 py-0.5 rounded border ${badge.className}`}>{badge.label}</span>
                          <span className="text-gray-500">{c.contributionType.replace(/_/g, ' ')}</span>
                        </div>
                      </li>
                    );
                  })}
                </ul>
              )}
            </section>

            <section className="bg-white rounded-lg border border-gray-200 p-5 space-y-3">
              <div className="flex items-center justify-between">
                <h2 className="font-semibold text-gray-900 flex items-center gap-2">
                  <Bell className="h-4 w-4 text-amber-600" />
                  Notifications ({unreadCount} unread)
                </h2>
                {unreadCount > 0 && (
                  <button
                    type="button"
                    onClick={() => void handleMarkAllRead()}
                    className="inline-flex items-center gap-1 text-xs text-blue-600 hover:underline"
                  >
                    <CheckCheck className="h-3.5 w-3.5" />
                    Mark all read
                  </button>
                )}
              </div>
              {notifications.length === 0 ? (
                <p className="text-xs text-gray-500">You are all caught up.</p>
              ) : (
                <ul className="space-y-2">
                  {notifications.slice(0, 6).map((n) => (
                    <li
                      key={n.id}
                      className={`p-2 rounded text-xs ${n.readAt ? 'bg-gray-50 text-gray-600' : 'bg-blue-50 text-blue-900'}`}
                    >
                      <div className="font-semibold">{n.title}</div>
                      <div>{n.message}</div>
                    </li>
                  ))}
                </ul>
              )}
              <div className="pt-2 border-t flex items-center gap-3 text-xs text-gray-500">
                <span className="inline-flex items-center gap-1"><ShieldCheck className="h-3.5 w-3.5" /> Reviewed governance</span>
                <span className="inline-flex items-center gap-1"><UserCheck className="h-3.5 w-3.5" /> Attributed history</span>
              </div>
            </section>
          </div>
        )}
      </div>
    </div>
  );
}
