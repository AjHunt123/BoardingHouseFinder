import { useEffect, useState, type FormEvent } from 'react';
import { Link, Navigate, useLocation } from 'react-router-dom';
import { DemoAccountPicker } from '../components/DemoAccountPicker';
import { ErrorBanner } from '../components/ErrorBanner';
import { useAuth } from '../hooks/useAuth';
import { loadDemoAccounts } from '../services/authService';
import type { DemoAccount } from '../types/api';
import { homePathFor } from '../utils/roles';

export function LoginPage() {
  const { login, loginWithGoogle, pendingGoogle, completeGoogle, cancelGoogle, user, error: authError, clearError } = useAuth();
  const location = useLocation();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [pickRole, setPickRole] = useState<'STUDENT' | 'LANDLORD'>('STUDENT');
  const [pickName, setPickName] = useState('');
  const [pickContact, setPickContact] = useState('');
  const [demoAccounts, setDemoAccounts] = useState<DemoAccount[]>([]);

  // The demo selector exists only while the backend runs in development; in production the list is empty.
  useEffect(() => {
    let active = true;
    loadDemoAccounts().then((accounts) => {
      if (active) setDemoAccounts(accounts);
    });
    return () => {
      active = false;
    };
  }, []);

  if (user) {
    const from = (location.state as { from?: string } | null)?.from;
    return <Navigate to={from && from !== '/login' ? from : homePathFor(user.role)} replace />;
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    clearError();
    try {
      await login(email, password); // on success `user` is set and the redirect above happens
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not log in.');
    } finally {
      setBusy(false);
    }
  }

  async function handleGoogle() {
    setBusy(true);
    setError(null);
    clearError();
    try {
      await loginWithGoogle(); // a returning user is redirected above; a new one gets the role step below
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not sign in with Google.');
    } finally {
      setBusy(false);
    }
  }

  async function handleComplete(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await completeGoogle(pickRole, pickName.trim() || pendingGoogle?.name || '', pickContact.trim() || undefined);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not finish creating your account.');
    } finally {
      setBusy(false);
    }
  }

  if (pendingGoogle) {
    return (
      <>
        <h2>Almost done</h2>
        <p className="muted">You signed in with Google as {pendingGoogle.email}. Tell us what you will use BoardingHouse Finder for.</p>
        <ErrorBanner message={error} />
        <form onSubmit={handleComplete} className="form">
          <fieldset className="role-choice">
            <legend>I am a...</legend>
            <label>
              <input type="radio" name="role" checked={pickRole === 'STUDENT'} onChange={() => setPickRole('STUDENT')} /> Student looking for a room
            </label>
            <label>
              <input type="radio" name="role" checked={pickRole === 'LANDLORD'} onChange={() => setPickRole('LANDLORD')} /> Landlord with a boarding house
            </label>
          </fieldset>
          <label>
            Full name
            <input value={pickName || pendingGoogle.name} onChange={(e) => setPickName(e.target.value)} maxLength={150} required />
          </label>
          <label>
            Contact number (optional)
            <input value={pickContact} onChange={(e) => setPickContact(e.target.value)} inputMode="tel" />
          </label>
          <button type="submit" className="btn" disabled={busy}>
            {busy ? 'Creating account...' : 'Continue'}
          </button>
          <button type="button" className="btn btn-secondary" disabled={busy} onClick={() => void cancelGoogle()}>
            Cancel
          </button>
        </form>
      </>
    );
  }

  return (
    <>
      <h2>Log in</h2>
      <ErrorBanner message={error ?? authError} />
      {demoAccounts.length > 0 && (
        <DemoAccountPicker
          accounts={demoAccounts}
          onPick={(account) => {
            setEmail(account.email);
            setPassword(account.password);
            setError(null);
          }}
        />
      )}
      <form onSubmit={handleSubmit} className="form">
        <label>
          Email
          <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} autoComplete="username" required />
        </label>
        <label>
          Password
          <input
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            autoComplete="current-password"
            required
          />
        </label>
        <button type="submit" className="btn" disabled={busy}>
          {busy ? 'Logging in...' : 'Log in'}
        </button>
      </form>
      <p className="muted small" style={{ textAlign: 'center' }}>or</p>
      <button type="button" className="btn btn-secondary" disabled={busy} onClick={handleGoogle}>
        Continue with Google
      </button>
      <p className="muted">
        New here? <Link to="/register">Create an account</Link>
      </p>
    </>
  );
}
