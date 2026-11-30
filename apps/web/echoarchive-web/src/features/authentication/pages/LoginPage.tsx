import React from 'react';
import { useAuth } from '../hooks/useAuth';
import { LoginButton } from '../components/LoginButton';
import { AuthenticationLayout } from '../components/AuthenticationLayout';

export function LoginPage() {
  const { login, loading } = useAuth();

  return (
    <AuthenticationLayout>
      <div className="text-center mb-8">
        <h2 className="text-2xl font-semibold text-gray-900">Welcome Back</h2>
        <p className="text-gray-600 mt-2">Sign in to access your cultural heritage collections</p>
      </div>

      <div className="space-y-4">
        <LoginButton onClick={login} loading={loading} />
        
        <div className="relative my-6">
          <div className="absolute inset-0 flex items-center">
            <div className="w-full border-t border-gray-300"></div>
          </div>
          <div className="relative flex justify-center text-sm">
            <span className="px-4 bg-white text-gray-500">Or continue with</span>
          </div>
        </div>

        <div className="text-center">
          <p className="text-sm text-gray-500">
            By signing in, you agree to our{' '}
            <a href="#" className="text-blue-600 hover:text-blue-800">Terms of Service</a> and{' '}
            <a href="#" className="text-blue-600 hover:text-blue-800">Privacy Policy</a>
          </p>
        </div>
      </div>
    </AuthenticationLayout>
  );
}