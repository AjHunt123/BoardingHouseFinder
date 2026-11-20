import { getApps, initializeApp } from 'firebase/app';
import { getAuth, type Auth } from 'firebase/auth';

const env = import.meta.env;

/** True when web/.env.local contains the Firebase API key. */
export function isFirebaseConfigured(): boolean {
  return Boolean(env.VITE_FIREBASE_API_KEY);
}

let auth: Auth | null = null;

/** Created on first use, so the app can show a friendly setup message instead of crashing when settings are missing. */
export function getFirebaseAuth(): Auth {
  if (!auth) {
    const projectId = env.VITE_FIREBASE_PROJECT_ID ?? 'boardinghouse-finder';
    const app =
      getApps()[0] ??
      initializeApp({
        apiKey: env.VITE_FIREBASE_API_KEY,
        authDomain: env.VITE_FIREBASE_AUTH_DOMAIN ?? `${projectId}.firebaseapp.com`,
        projectId,
        appId: env.VITE_FIREBASE_APP_ID,
      });
    auth = getAuth(app);
  }
  return auth;
}
