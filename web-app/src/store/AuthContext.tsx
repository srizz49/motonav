import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { onAuthStateChanged } from 'firebase/auth';
import { auth } from '../services/firebase';
import { authService, type AuthResult } from '../services/authService';
import { profileService } from '../services/profileService';
import type { User } from '../types/models';

const STORAGE_KEY = 'motonav_user';

interface AuthContextValue {
  user: User | null;
  isAuthenticated: boolean;
  isInitializing: boolean;
  login: (email: string, password: string) => Promise<AuthResult>;
  register: (name: string, email: string, password: string) => Promise<AuthResult>;
  checkVerification: () => Promise<AuthResult>;
  resendVerification: () => Promise<void>;
  sendPasswordReset: (email: string) => Promise<void>;
  logout: () => Promise<void>;
  refreshUser: () => Promise<void>;
  updateLocalUser: (patch: Partial<User>) => void;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<User | null>(null);
  const [isInitializing, setIsInitializing] = useState(true);

  useEffect(() => {
    const unsub = onAuthStateChanged(auth, async (fbUser) => {
      if (fbUser && fbUser.emailVerified) {
        try {
          const prof = await profileService.getProfile(fbUser.uid);
          localStorage.setItem(STORAGE_KEY, JSON.stringify(prof));
          setUser(prof);
        } catch {
          const fallback: User = {
            id: fbUser.uid,
            name: fbUser.displayName || fbUser.email?.split('@')[0] || 'Rider',
            email: fbUser.email || '',
          };
          localStorage.setItem(STORAGE_KEY, JSON.stringify(fallback));
          setUser(fallback);
        }
      } else {
        localStorage.removeItem(STORAGE_KEY);
        setUser(null);
      }
      setIsInitializing(false);
    });
    return () => unsub();
  }, []);

  const login = useCallback(async (email: string, password: string) => {
    const res = await authService.login(email, password);
    if (res.status === 'authenticated') {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(res.user));
      setUser(res.user);
    }
    return res;
  }, []);

  const register = useCallback(async (name: string, email: string, password: string) => {
    return authService.register(name, email, password);
  }, []);

  const checkVerification = useCallback(async () => {
    const res = await authService.checkVerification();
    if (res.status === 'authenticated') {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(res.user));
      setUser(res.user);
    }
    return res;
  }, []);

  const resendVerification = useCallback(async () => {
    await authService.resendVerification();
  }, []);

  const sendPasswordReset = useCallback(async (email: string) => {
    await authService.sendPasswordReset(email);
  }, []);

  const logout = useCallback(async () => {
    await authService.logout();
    localStorage.removeItem(STORAGE_KEY);
    setUser(null);
  }, []);

  const refreshUser = useCallback(async () => {
    if (!user?.id) return;
    try {
      const fresh = await profileService.getProfile(user.id);
      localStorage.setItem(STORAGE_KEY, JSON.stringify(fresh));
      setUser(fresh);
    } catch {
      // Keep current state if offline
    }
  }, [user?.id]);

  const updateLocalUser = useCallback((patch: Partial<User>) => {
    setUser((prev) => {
      if (!prev) return prev;
      const next = { ...prev, ...patch };
      localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
      return next;
    });
  }, []);

  return (
    <AuthContext.Provider
      value={{
        user,
        isAuthenticated: Boolean(user?.id),
        isInitializing,
        login,
        register,
        checkVerification,
        resendVerification,
        sendPasswordReset,
        logout,
        refreshUser,
        updateLocalUser,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = (): AuthContextValue => {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
};
