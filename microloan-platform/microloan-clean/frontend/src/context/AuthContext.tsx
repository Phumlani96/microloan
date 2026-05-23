// src/context/AuthContext.tsx
import React, { createContext, useContext, useState, useEffect, useCallback, ReactNode } from 'react';
import { AuthResponse, UserRole } from '../types';
import { authService } from '../api/services/index';

interface AuthContextType {
  user: AuthUser | null;
  token: string | null;
  isAuthenticated: boolean;
  isAdmin: boolean;
  isLoading: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (email: string, password: string, fullName: string, phone?: string, role?: UserRole) => Promise<void>;
  logout: () => void;
}

interface AuthUser {
  id: string;
  email: string;
  fullName: string;
  role: UserRole;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const AuthProvider: React.FC<{ children: ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [token, setToken] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  // Restore session from localStorage on mount
  useEffect(() => {
    const savedToken = localStorage.getItem('accessToken');
    const savedUser = localStorage.getItem('authUser');
    if (savedToken && savedUser) {
      setToken(savedToken);
      setUser(JSON.parse(savedUser));
    }
    setIsLoading(false);
  }, []);

  const persist = (authResp: AuthResponse) => {
    localStorage.setItem('accessToken', authResp.accessToken);
    localStorage.setItem('refreshToken', authResp.refreshToken);
    const u: AuthUser = {
      id: authResp.userId,
      email: authResp.email,
      fullName: authResp.fullName,
      role: authResp.role as UserRole,
    };
    localStorage.setItem('authUser', JSON.stringify(u));
    setToken(authResp.accessToken);
    setUser(u);
  };

  const login = useCallback(async (email: string, password: string) => {
    const resp = await authService.login({ email, password });
    persist(resp);
  }, []);

  const register = useCallback(async (
    email: string, password: string, fullName: string, phone?: string, role?: UserRole
  ) => {
    const resp = await authService.register({ email, password, fullName, phone, role });
    persist(resp);
  }, []);

  const logout = useCallback(() => {
    localStorage.removeItem('accessToken');
    localStorage.removeItem('refreshToken');
    localStorage.removeItem('authUser');
    setToken(null);
    setUser(null);
    window.location.href = '/login';
  }, []);

  const value: AuthContextType = {
    user,
    token,
    isAuthenticated: !!user,
    isAdmin: user?.role === 'ADMIN',
    isLoading,
    login,
    register,
    logout,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export const useAuth = (): AuthContextType => {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
};
