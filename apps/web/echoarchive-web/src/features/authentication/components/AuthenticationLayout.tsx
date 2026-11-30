import React from 'react';

interface AuthenticationLayoutProps {
  children: React.ReactNode;
}

export function AuthenticationLayout({ children }: AuthenticationLayoutProps) {
  return (
    <div className="min-h-screen bg-gradient-to-br from-blue-50 via-white to-purple-50 flex flex-col items-center justify-center p-4">
      <div className="max-w-md w-full">
        <div className="text-center mb-8">
          <div className="inline-flex items-center justify-center w-16 h-16 bg-gradient-to-r from-blue-600 to-purple-600 rounded-xl mb-4 shadow-lg">
            <svg className="w-8 h-8 text-white" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 6.253v13m0-13C10.832 5.477 9.246 5 7.5 5S4.168 5.477 3 6.253v13C4.168 18.477 5.754 18 7.5 18s3.332.477 4.5 1.253m0-13C13.168 5.477 14.754 5 16.5 5c1.747 0 3.332.477 4.5 1.253v13C19.832 18.477 18.247 18 16.5 18c-1.746 0-3.332.477-4.5 1.253" />
            </svg>
          </div>
          <h1 className="text-4xl font-bold text-gray-900 tracking-tight">EchoArchive</h1>
          <p className="text-gray-600 mt-2 text-lg">Digital Cultural Heritage Platform</p>
        </div>
        
        <div className="bg-white rounded-2xl shadow-xl p-8">
          {children}
        </div>
        
        <p className="text-center text-sm text-gray-500 mt-6">
          © 2026 EchoArchive. All rights reserved. • 
          <a href="#" className="ml-2 text-blue-600 hover:text-blue-800">Terms</a> • 
          <a href="#" className="ml-2 text-blue-600 hover:text-blue-800">Privacy</a>
        </p>
      </div>
    </div>
  );
}