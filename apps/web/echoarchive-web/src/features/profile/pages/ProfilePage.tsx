import React from 'react';
import { useAuth } from '../authentication/hooks/useAuth';
import { ProfileForm } from '../components/ProfileForm';

export function ProfilePage() {
  const { user, loading } = useAuth();

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-600"></div>
      </div>
    );
  }

  if (!user) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <div className="text-center">
          <h2 className="text-xl font-semibold text-gray-900">Not authenticated</h2>
          <p className="text-gray-600 mt-2">Please sign in to view your profile</p>
        </div>
      </div>
    );
  }

  const handleSubmit = async (data: { displayName: string; preferredLanguage: string }) => {
    console.log('Updating profile:', data);
    // TODO: Implement profile update API call
  };

  return (
    <div className="min-h-screen bg-gray-50 py-8">
      <div className="max-w-3xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="bg-white shadow rounded-lg">
          <div className="px-4 py-5 sm:px-6 border-b border-gray-200">
            <h2 className="text-lg font-medium leading-6 text-gray-900">User Profile</h2>
            <p className="mt-1 max-w-2xl text-sm text-gray-500">Personal information and account settings</p>
          </div>
          <div className="px-4 py-5 sm:p-6">
            <ProfileForm user={user} onSubmit={handleSubmit} />
          </div>
        </div>
      </div>
    </div>
  );
}