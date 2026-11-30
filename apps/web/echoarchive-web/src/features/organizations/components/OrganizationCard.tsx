import React from 'react';

interface OrganizationCardProps {
  organization: {
    id: string;
    name: string;
    description?: string;
    role: string;
  };
  onManage?: () => void;
}

export function OrganizationCard({ organization, onManage }: OrganizationCardProps) {
  return (
    <div className="bg-white rounded-lg shadow p-6 hover:shadow-md transition-shadow">
      <div className="flex items-start justify-between">
        <div>
          <h3 className="text-lg font-semibold text-gray-900">{organization.name}</h3>
          {organization.description && (
            <p className="mt-2 text-sm text-gray-600">{organization.description}</p>
          )}
        </div>
        <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium bg-blue-100 text-blue-800">
          {organization.role}
        </span>
      </div>
      {onManage && (
        <div className="mt-4 pt-4 border-t border-gray-100">
          <button
            onClick={onManage}
            className="text-blue-600 hover:text-blue-800 font-medium text-sm"
          >
            Manage Organization
          </button>
        </div>
      )}
    </div>
  );
}