import React, { createContext, useContext, useState, useEffect } from 'react';
import { authService } from '../services/authService';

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

interface AuthContextType {
  user: User | null;
  organizations: Organization[];
  loading: boolean;
  login: () => Promise<void>;
  logout: () => Promise<void>;
  isAuthenticated: boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [organizations, setOrganizations] = useState<Organization[]>([]);
  const [loading, setLoading] = useState(true);
  const [isAuthenticated, setIsAuthenticated] = useState(false);

  useEffect(() => {
    checkAuthentication();
  }, []);

  async function checkAuthentication() {
    if (authService.isAuthenticated()) {
      await loadUserProfile();
    } else {
      setLoading(false);
    }
  }

  async function loadUserProfile() {
    try {
      const token = await authService.getAccessToken();
      const response = await fetch('http://localhost:8080/api/v1/auth/me', {
        headers: {
          'Authorization': `Bearer ${token}`
        }
      });

      if (response.ok) {
        const data = await response.json();
        setUser(data.user);
        setOrganizations(data.organizations || []);
        setIsAuthenticated(true);
      }
    } catch (error) {
      console.error('Failed to load user profile:', error);
      await authService.logout();
      setIsAuthenticated(false);
    } finally {
      setLoading(false);
    }
  }

  async function login() {
    await authService.login();
    await loadUserProfile();
  }

  async function logout() {
    await authService.logout();
    setUser(null);
    setOrganizations([]);
    setIsAuthenticated(false);
  }

  return (
    <AuthContext.Provider value={{
      user,
      organizations,
      loading,
      login,
      logout,
      isAuthenticated
    }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}