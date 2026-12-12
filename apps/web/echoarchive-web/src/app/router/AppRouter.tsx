import React, { useState } from 'react';
import { BrowserRouter, Routes, Route, Navigate, Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../features/authentication/hooks/useAuth';
import { LoginPage } from '../features/authentication/pages/LoginPage';
import { CallbackPage } from '../features/authentication/pages/CallbackPage';
import { ProfilePage } from '../features/profile/pages/ProfilePage';
import { OrganizationsPage } from '../features/organizations/pages/OrganizationsPage';
import { SearchPage } from '../../features/search/pages/SearchPage';
import { SourceViewerPage } from '../../features/search/pages/SourceViewerPage';
import { SearchAdminPage } from '../../features/search/pages/SearchAdminPage';
import { AiDiscoveryPage } from '../../features/ai/pages/AiDiscoveryPage';
import { AiAdminPage } from '../../features/ai/pages/AiAdminPage';
import { CommunityDashboardPage } from '../../features/community/pages/CommunityDashboardPage';
import { DiscussionExplorerPage } from '../../features/community/pages/DiscussionExplorerPage';
import { ContributionWorkspacePage } from '../../features/community/pages/ContributionWorkspacePage';
import { CommunityProfilePage } from '../../features/community/pages/CommunityProfilePage';
import { DiscoveryExplorerPage } from '../../features/discovery/pages/DiscoveryExplorerPage';
import { PersonalizedDiscoveryPage } from '../../features/discovery-intelligence/pages/PersonalizedDiscoveryPage';
import { KnowledgeGraphAndPathwaysPage } from '../../features/discovery-intelligence/pages/KnowledgeGraphAndPathwaysPage';
import { DiscoveryPreferencesPage } from '../../features/discovery-intelligence/pages/DiscoveryPreferencesPage';
import { RelationshipGovernancePage } from '../../features/discovery-intelligence/pages/RelationshipGovernancePage';
import { IntegrationsDashboardPage } from '../../features/interoperability/pages/IntegrationsDashboardPage';
import { ImportReviewAndSyncPage } from '../../features/interoperability/pages/ImportReviewAndSyncPage';
import { ExportsAndIiifPage } from '../../features/interoperability/pages/ExportsAndIiifPage';
import { PrivacyAndGovernancePage } from '../../features/governance/pages/PrivacyAndGovernancePage';
import { AnalyticsDashboardPage } from '../../features/analytics/pages/AnalyticsDashboardPage';
import { PlatformAnalyticsPage } from '../../features/analytics/pages/PlatformAnalyticsPage';

function AppRoutes() {
  const { isAuthenticated, user } = useAuth();

  if (user === undefined) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-600"></div>
      </div>
    );
  }

  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/auth/callback" element={<CallbackPage />} />
      <Route path="/dashboard" element={
        isAuthenticated ? <DashboardLayout /> : <Navigate to="/login" replace />
      } />
      <Route path="/search" element={
        isAuthenticated ? <SearchPage /> : <Navigate to="/login" replace />
      } />
      <Route path="/search/sources/:sourceType/:sourceId" element={
        isAuthenticated ? <SourceViewerPage /> : <Navigate to="/login" replace />
      } />
      <Route path="/search/admin" element={
        isAuthenticated ? <SearchAdminPage /> : <Navigate to="/login" replace />
      } />
      <Route path="/ai" element={
        isAuthenticated ? <AiDiscoveryPage /> : <Navigate to="/login" replace />
      } />
      <Route path="/ai/admin" element={
        isAuthenticated ? <AiAdminPage /> : <Navigate to="/login" replace />
      } />
      <Route path="/community" element={
        isAuthenticated ? <CommunityDashboardPage /> : <Navigate to="/login" replace />
      } />
      <Route path="/community/discussions" element={
        isAuthenticated ? <DiscussionExplorerPage /> : <Navigate to="/login" replace />
      } />
      <Route path="/community/contributions" element={
        isAuthenticated ? <ContributionWorkspacePage /> : <Navigate to="/login" replace />
      } />
      <Route path="/community/profile" element={
        isAuthenticated ? <CommunityProfilePage /> : <Navigate to="/login" replace />
      } />
      <Route path="/discovery" element={
        isAuthenticated ? <DiscoveryExplorerPage /> : <Navigate to="/login" replace />
      } />
      <Route path="/discover" element={
        isAuthenticated ? <PersonalizedDiscoveryPage /> : <Navigate to="/login" replace />
      } />
      <Route path="/discover/pathways" element={
        isAuthenticated ? <KnowledgeGraphAndPathwaysPage /> : <Navigate to="/login" replace />
      } />
      <Route path="/settings/discovery" element={
        isAuthenticated ? <DiscoveryPreferencesPage /> : <Navigate to="/login" replace />
      } />
      <Route path="/admin/relationships" element={
        isAuthenticated ? <RelationshipGovernancePage /> : <Navigate to="/login" replace />
      } />
      <Route path="/integrations" element={
        isAuthenticated ? <IntegrationsDashboardPage /> : <Navigate to="/login" replace />
      } />
      <Route path="/integrations/imports" element={
        isAuthenticated ? <ImportReviewAndSyncPage /> : <Navigate to="/login" replace />
      } />
      <Route path="/integrations/exports" element={
        isAuthenticated ? <ExportsAndIiifPage /> : <Navigate to="/login" replace />
      } />
      <Route path="/integrations/iiif" element={
        isAuthenticated ? <ExportsAndIiifPage /> : <Navigate to="/login" replace />
      } />
      <Route path="/governance/privacy" element={
        isAuthenticated ? <PrivacyAndGovernancePage /> : <Navigate to="/login" replace />
      } />
      <Route path="/analytics" element={
        isAuthenticated ? <AnalyticsDashboardPage /> : <Navigate to="/login" replace />
      } />
      <Route path="/admin/analytics" element={
        isAuthenticated ? <PlatformAnalyticsPage /> : <Navigate to="/login" replace />
      } />
      <Route path="/profile" element={
        isAuthenticated ? <ProfilePage /> : <Navigate to="/login" replace />
      } />
      <Route path="/organizations" element={
        isAuthenticated ? <OrganizationsPage /> : <Navigate to="/login" replace />
      } />
      <Route path="/" element={<Navigate to="/dashboard" replace />} />
    </Routes>
  );
}

function DashboardLayout() {
  const [globalQuery, setGlobalQuery] = useState('');
  const navigate = useNavigate();

  function handleGlobalSearch(e: React.FormEvent) {
    e.preventDefault();
    const q = globalQuery.trim();
    navigate(q ? `/search?q=${encodeURIComponent(q)}` : '/search');
  }

  return (
    <div className="min-h-screen bg-gray-50">
      <nav className="bg-white shadow-sm">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex justify-between h-16 gap-4">
            <div className="flex items-center">
              <div className="flex-shrink-0 flex items-center">
                <svg className="h-8 w-8 text-blue-600" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 6.253v13m0-13C10.832 5.477 9.246 5 7.5 5S4.168 5.477 3 6.253v13C4.168 18.477 5.754 18 7.5 18s3.332.477 4.5 1.253m0-13C13.168 5.477 14.754 5 16.5 5c1.747 0 3.332.477 4.5 1.253v13C19.832 18.477 18.247 18 16.5 18c-1.746 0-3.332.477-4.5 1.253" />
                </svg>
                <span className="ml-2 text-xl font-bold text-gray-900">EchoArchive</span>
              </div>
            </div>
            <form onSubmit={handleGlobalSearch} className="flex-1 max-w-md flex items-center">
              <input
                type="search"
                value={globalQuery}
                onChange={(e) => setGlobalQuery(e.target.value)}
                placeholder="Search knowledge archive..."
                aria-label="Global search"
                className="w-full px-3 py-1.5 text-sm border border-gray-300 rounded-md focus:ring-2 focus:ring-blue-500 focus:border-blue-500"
              />
            </form>
            <div className="flex items-center gap-4">
              <Link to="/search" className="text-gray-700 hover:text-gray-900 px-3 py-2 rounded-md text-sm font-medium">
                Search
              </Link>
              <Link to="/ai" className="text-blue-700 hover:text-blue-900 px-3 py-2 rounded-md text-sm font-semibold">
                AI Assistant
              </Link>
              <Link to="/community" className="text-emerald-700 hover:text-emerald-900 px-3 py-2 rounded-md text-sm font-semibold">
                Community
              </Link>
              <Link to="/discover" className="text-purple-700 hover:text-purple-900 px-3 py-2 rounded-md text-sm font-semibold">
                AI Discover
              </Link>
              <Link to="/integrations" className="text-teal-700 hover:text-teal-900 px-3 py-2 rounded-md text-sm font-semibold">
                Integrations
              </Link>
              <Link to="/governance/privacy" className="text-slate-700 hover:text-slate-900 px-3 py-2 rounded-md text-sm font-semibold">
                Privacy & Rights
              </Link>
              <Link to="/discovery" className="text-amber-700 hover:text-amber-900 px-3 py-2 rounded-md text-sm font-semibold">
                Map & Timeline
              </Link>
              <Link to="/analytics" className="text-indigo-700 hover:text-indigo-900 px-3 py-2 rounded-md text-sm font-semibold">
                Analytics
              </Link>
              <Link to="/profile" className="text-gray-700 hover:text-gray-900 px-3 py-2 rounded-md text-sm font-medium">
                Profile
              </Link>
              <Link to="/organizations" className="text-gray-700 hover:text-gray-900 px-3 py-2 rounded-md text-sm font-medium">
                Organizations
              </Link>
            </div>
          </div>
        </div>
      </nav>
      <main className="py-10">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="text-center">
            <h1 className="text-3xl font-bold text-gray-900">Dashboard</h1>
            <p className="mt-2 text-gray-600">Welcome to EchoArchive</p>
          </div>
          <div className="mt-8">
            <div className="bg-white rounded-lg shadow p-8 flex flex-col sm:flex-row items-center justify-between gap-4">
              <p className="text-gray-600">Explore cultural archives, transcripts, and verified community knowledge.</p>
              <Link
                to="/search"
                className="px-4 py-2 bg-blue-600 text-white rounded-md text-sm font-medium hover:bg-blue-700"
              >
                Open Knowledge Search
              </Link>
            </div>
          </div>
        </div>
      </main>
    </div>
  );
}

export function AppRouter() {
  return (
    <BrowserRouter>
      <AppRoutes />
    </BrowserRouter>
  );
}