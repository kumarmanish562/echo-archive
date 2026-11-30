import { useState, useEffect } from 'react';
import { authService, AuthService } from '../services/authService';

interface User {
  id: string;
  email: string;
  displayName: string;
}

interface Organization {
  id: string;
  name: string;
  role: string;
}

export function useAuth() {
  const [user, setUser] = useState<User | null>(null);
  const [organizations, setOrganizations] = useState<Organization[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (authService.isAuthenticated()) {
      loadUserProfile();
    } else {
      setLoading(false);
    }
  }, []);

  async function loadUserProfile() {
    try {
      const token = await authService.getAccessToken();
      const response = await fetch('/api/v1/auth/me', {
        headers: { 'Authorization': `Bearer ${token}` }
      });

      if (response.ok) {
        const data = await response.json();
        setUser(data.user);
        setOrganizations(data.organizations || []);
      } else {
        throw new Error('Failed to load user profile');
      }
    } catch (err) {
      console.error('Failed to load user profile:', err);
      setError('Authentication required. Please sign in again.');
      authService.logout();
    } finally {
      setLoading(false);
    }
  }

  async function login() {
    setLoading(true);
    setError(null);
    try {
      await authService.login();
    } catch (err) {
      setError('Failed to initiate login. Please try again.');
      setLoading(false);
    }
  }

  async function handleCallback(code: string) {
    setLoading(true);
    setError(null);
    try {
      await authService.handleCallback(code);
      await loadUserProfile();
    } catch (err) {
      setError('Failed to complete authentication. Please try again.');
      setLoading(false);
    }
  }

  async function logout() {
    try {
      await authService.logout();
    } finally {
      setUser(null);
      setOrganizations([]);
    }
  }

  return {
    user,
    organizations,
    loading,
    error,
    login,
    handleCallback,
    logout,
    isAuthenticated: authService.isAuthenticated()
  };
}