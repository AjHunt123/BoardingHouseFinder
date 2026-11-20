import { useEffect, useState, type FormEvent } from 'react';
import { Link, Navigate, useLocation } from 'react-router-dom';
import { DemoAccountPicker } from '../components/DemoAccountPicker';
import { ErrorBanner } from '../components/ErrorBanner';
import { useAuth } from '../hooks/useAuth';
import { loadDemoAccounts } from '../services/authService';
import type { DemoAccount } from '../types/api';
import { homePathFor } from '../utils/roles';

export function LoginPage() {
  const { login, user, error: authError, clearError } = useAuth();
  const location = useLocation();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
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
      <p className="muted">
        New here? <Link to="/register">Create an account</Link>
      </p>
    </>
  );
}
