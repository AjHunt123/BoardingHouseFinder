import { createContext, useCallback, useEffect, useMemo, useRef, useState, type ReactNode } from 'react';
import { ApiError, setTokenProvider } from '../services/api';
import {
  completeGoogleAccount,
  currentToken,
  fetchMyProfile,
  friendlyAuthError,
  onAuthChange,
  registerAccount,
  sendPresence,
  signInWithGoogle,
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
  /** Google sign-in. Resolves with the profile, or null when this Google account is new and still has to choose a role. */
  loginWithGoogle: () => Promise<UserProfile | null>;
  /** Set after a first Google sign-in until the person chooses Student or Landlord. */
  pendingGoogle: { email: string; name: string } | null;
  completeGoogle: (role: 'STUDENT' | 'LANDLORD', fullName: string, contactNumber?: string) => Promise<UserProfile>;
  /** Cancels a half-finished Google sign-up. */
  cancelGoogle: () => Promise<void>;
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

/** How often the app tells the server it is still open (the server stores at most one write a minute). */
export const PING_INTERVAL_MS = 120_000;
const SESSION_FLAG = 'bhf.presence.session';

function firstOfSession(): boolean {
  try {
    if (sessionStorage.getItem(SESSION_FLAG)) return false;
    sessionStorage.setItem(SESSION_FLAG, '1');
  } catch {
    /* storage unavailable: treat every load as a new session */
  }
  return true;
}

function clearSessionFlag() {
  try {
    sessionStorage.removeItem(SESSION_FLAG);
  } catch {
    /* ignore */
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserProfile | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  // While login() runs it loads the profile itself, so the listener below must stay out of the way.
  const manualLogin = useRef(false);
  const [pendingGoogle, setPendingGoogle] = useState<{ email: string; name: string } | null>(null);
  const uid = user?.uid;

  // Presence: tell the server we are online now and then every couple of minutes while a user is logged in.
  useEffect(() => {
    if (!uid) return undefined;
    void sendPresence(firstOfSession() ? 'login' : 'ping');
    const timer = window.setInterval(() => void sendPresence('ping'), PING_INTERVAL_MS);
    return () => window.clearInterval(timer);
  }, [uid]);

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
        if (e instanceof ApiError && e.status === 404 && firebaseUser.providerData.some((p) => p.providerId === 'google.com')) {
          // Google sign-in that never finished choosing a role (for example the page was reloaded)
          setPendingGoogle({ email: firebaseUser.email ?? '', name: firebaseUser.displayName ?? '' });
          setLoading(false);
          return;
        }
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

  const loginWithGoogle = useCallback(async () => {
    manualLogin.current = true;
    setError(null);
    try {
      const google = await signInWithGoogle();
      try {
        const profile = await fetchMyProfile();
        setUser(profile);
        return profile;
      } catch (e) {
        if (e instanceof ApiError && e.status === 404) {
          setPendingGoogle(google); // new to this site: ask Student or Landlord next
          return null;
        }
        throw e;
      }
    } catch (e) {
      await signOutUser().catch(() => undefined);
      setUser(null);
      throw new Error(messageOf(e));
    } finally {
      manualLogin.current = false;
      setLoading(false);
    }
  }, []);

  const completeGoogle = useCallback(async (role: 'STUDENT' | 'LANDLORD', fullName: string, contactNumber?: string) => {
    const profile = await completeGoogleAccount(role, fullName, contactNumber);
    setPendingGoogle(null);
    setUser(profile);
    return profile;
  }, []);

  const cancelGoogle = useCallback(async () => {
    setPendingGoogle(null);
    await signOutUser().catch(() => undefined);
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
    await sendPresence('logout'); // must happen while the token is still valid
    clearSessionFlag();
    await signOutUser();
    setUser(null);
  }, []);

  const clearError = useCallback(() => setError(null), []);

  const value = useMemo<AuthState>(
    () => ({ user, loading, error, login, loginWithGoogle, pendingGoogle, completeGoogle, cancelGoogle, register, logout, clearError, refreshProfile }),
    [user, loading, error, login, loginWithGoogle, pendingGoogle, completeGoogle, cancelGoogle, register, logout, clearError, refreshProfile],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
