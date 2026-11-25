import { GoogleAuthProvider, onAuthStateChanged, signInWithEmailAndPassword, signInWithPopup, signOut, type User } from 'firebase/auth';
import { api } from './api';
import { getFirebaseAuth } from './firebase';
import type { DemoAccount, RegisterRequest, UserProfile } from '../types/api';

export function onAuthChange(callback: (user: User | null) => void): () => void {
  return onAuthStateChanged(getFirebaseAuth(), callback);
}

/** The current Firebase ID token (refreshed automatically when it is about to expire). */
export async function currentToken(): Promise<string | null> {
  const user = getFirebaseAuth().currentUser;
  return user ? user.getIdToken() : null;
}

export async function signInWithPassword(email: string, password: string): Promise<void> {
  await signInWithEmailAndPassword(getFirebaseAuth(), email.trim(), password);
}

/** Opens the Google account chooser. Resolves with the Google name and email of the person who signed in. */
export async function signInWithGoogle(): Promise<{ email: string; name: string }> {
  const provider = new GoogleAuthProvider();
  provider.setCustomParameters({ prompt: 'select_account' });
  const result = await signInWithPopup(getFirebaseAuth(), provider);
  return { email: result.user.email ?? '', name: result.user.displayName ?? '' };
}

/** After a first Google sign-in: creates the profile with the chosen role, then refreshes the token so it carries the role. */
export async function completeGoogleAccount(role: 'STUDENT' | 'LANDLORD', fullName: string, contactNumber?: string): Promise<UserProfile> {
  const profile = await api.post<UserProfile>('/api/auth/google/complete', { role, fullName, contactNumber });
  await getFirebaseAuth().currentUser?.getIdToken(true);
  return profile;
}

/** Tells the server this person is online (used by the administrator's User activity page). Never throws. */
export async function sendPresence(kind: 'login' | 'ping' | 'logout'): Promise<void> {
  try {
    await api.post(`/api/presence/${kind}`);
  } catch {
    /* presence is best-effort */
  }
}

export async function signOutUser(): Promise<void> {
  await signOut(getFirebaseAuth());
}

export function registerAccount(request: RegisterRequest): Promise<UserProfile> {
  return api.post<UserProfile>('/api/auth/register', request, { auth: false });
}

export function fetchMyProfile(): Promise<UserProfile> {
  return api.get<UserProfile>('/api/users/me');
}

/**
 * The accounts for the development-only demo selector. The endpoint does not exist in production,
 * so any failure means "no selector": it returns an empty list instead of an error.
 */
export async function loadDemoAccounts(): Promise<DemoAccount[]> {
  try {
    return await api.get<DemoAccount[]>('/api/dev/demo-accounts');
  } catch {
    return [];
  }
}

/** Turns a Firebase sign-in error into a sentence a student can understand. */
export function friendlyAuthError(error: unknown): string {
  const code = typeof error === 'object' && error !== null && 'code' in error ? String((error as { code: unknown }).code) : '';
  if (code.startsWith('auth/api-key')) {
    return 'The Firebase API key in web/.env.local is not valid. Put your real Web API key there and restart npm run dev.';
  }
  switch (code) {
    case 'auth/invalid-credential':
    case 'auth/wrong-password':
    case 'auth/user-not-found':
    case 'auth/invalid-email':
      return 'Wrong email or password.';
    case 'auth/user-disabled':
      return 'This account is suspended or deactivated. Please contact an administrator.';
    case 'auth/popup-closed-by-user':
    case 'auth/cancelled-popup-request':
      return 'Google sign-in was cancelled.';
    case 'auth/popup-blocked':
      return 'Your browser blocked the Google sign-in window. Allow pop-ups for this site and try again.';
    case 'auth/unauthorized-domain':
      return 'This website address is not allowed for Google sign-in yet. Add it under Firebase > Authentication > Settings > Authorized domains.';
    case 'auth/operation-not-allowed':
      return 'Google sign-in is not turned on in Firebase yet (Authentication > Sign-in method > Google).';
    case 'auth/account-exists-with-different-credential':
      return 'An account with this email already exists. Log in with your email and password instead.';
    case 'auth/too-many-requests':
      return 'Too many attempts. Please wait a minute and try again.';
    case 'auth/network-request-failed':
      return 'Network problem. Check your internet connection and try again.';
    case 'auth/invalid-api-key':
    case 'auth/api-key-not-valid':
    case 'auth/api-key-not-valid.-please-pass-a-valid-api-key.':
      return 'The Firebase API key in web/.env.local is not valid. Put your real Web API key there and restart npm run dev.';
    default:
      return error instanceof Error ? error.message : 'Something went wrong. Please try again.';
  }
}
