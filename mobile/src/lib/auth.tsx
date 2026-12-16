import { createContext, useContext, useEffect, useState, type ReactNode } from 'react';
import * as api from './api';

type AuthState = {
  loading: boolean;
  user: api.User | null;
  signIn: (email: string, password: string) => Promise<void>;
  signOut: () => Promise<void>;
};

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [loading, setLoading] = useState(true);
  const [user, setUser] = useState<api.User | null>(null);

  useEffect(() => {
    api.setSessionExpiredHandler(() => setUser(null));
    (async () => {
      try {
        if (await api.getToken()) setUser(await api.getProfile());
      } catch (e) {
        // Mat mang thi giu token, nguoi dung dang nhap lai neu can
        if (e instanceof api.ApiError && (e.status === 401 || e.status === 403)) await api.clearTokens();
      } finally {
        setLoading(false);
      }
    })();
    return () => api.setSessionExpiredHandler(null);
  }, []);

  const value: AuthState = {
    loading,
    user,
    signIn: async (email, password) => setUser(await api.login(email, password)),
    signOut: async () => {
      await api.logout();
      setUser(null);
    },
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth phai nam trong AuthProvider');
  return ctx;
}
