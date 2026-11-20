import { createContext, useCallback, useEffect, useMemo, useRef, useState, type ReactNode } from 'react';
import { ApiError, setTokenProvider } from '../services/api';
import {
  currentToken,
  fetchMyProfile,
  friendlyAuthError,
  onAuthChange,
  registerAccount,
  signInWithPassword,
  signOutUser,
} from '../services/authService';
import type { RegisterRequest, UserProfile } from '../types/api';

export interface AuthState {
  /** The logged-in user's profile from the API, or null when logged out. */
  user: UserProfile | null;
  /** True while the app is checking whether someone is already logged in. */
  loading: boolean;
  /** A message to show on the login page (for example when the account is suspended). */
  error: string | null;
  login: (email: string, password: string) => Promise<UserProfile>;
  register: (request: RegisterRequest) => Promise<UserProfile>;
  logout: () => Promise<void>;
  clearError: () => void;
  /** Reloads the profile (for example after the verification status changed). */
  refreshProfile: () => Promise<void>;
}

export const AuthContext = createContext<AuthState | null>(null);

function messageOf(error: unknown): string {
  return error instanceof ApiError ? error.message : friendlyAuthError(error);
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserProfile | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  // While login() runs it loads the profile itself, so the listener below must stay out of the way.
  const manualLogin = useRef(false);

  useEffect(() => {
    setTokenProvider(currentToken);
    return onAuthChange(async (firebaseUser) => {
      if (manualLogin.current) return;
      if (!firebaseUser) {
        setUser(null);
        setLoading(false);
        return;
      }
      try {
        setUser(await fetchMyProfile());
      } catch (e) {
        setUser(null);
        setError(messageOf(e));
        await signOutUser().catch(() => undefined);
      } finally {
        setLoading(false);
      }
    });
  }, []);

  const login = useCallback(async (email: string, password: string) => {
    manualLogin.current = true;
    setError(null);
    try {
      await signInWithPassword(email, password);
      const profile = await fetchMyProfile(); // answers 403 when the account is suspended
      setUser(profile);
      return profile;
    } catch (e) {
      await signOutUser().catch(() => undefined);
      setUser(null);
      throw new Error(messageOf(e));
    } finally {
      manualLogin.current = false;
      setLoading(false);
    }
  }, []);

  const register = useCallback(
    async (request: RegisterRequest) => {
      await registerAccount(request); // ApiError with fieldErrors is passed on to the form
      return login(request.email, request.password);
    },
    [login],
  );

  const refreshProfile = useCallback(async () => {
    try {
      setUser(await fetchMyProfile());
    } catch {
      /* keep the old profile; the next request will show the real problem */
    }
  }, []);

  const logout = useCallback(async () => {
    await signOutUser();
    setUser(null);
  }, []);

  const clearError = useCallback(() => setError(null), []);

  const value = useMemo<AuthState>(
    () => ({ user, loading, error, login, register, logout, clearError, refreshProfile }),
    [user, loading, error, login, register, logout, clearError, refreshProfile],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
