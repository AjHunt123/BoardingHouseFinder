import { useEffect, useState, type FormEvent } from 'react';
import { ErrorBanner } from '../components/ErrorBanner';
import { InfoBanner } from '../components/InfoBanner';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../hooks/useAuth';
import { ApiError, api } from '../services/api';
import type { UserProfile } from '../types/api';
import { formatDate } from '../utils/format';
import { roleLabel } from '../utils/roles';

/** Same rule as the server: 7-20 digits, spaces, + ( ) or -. */
export const PHONE_RULE = /^[0-9+()\-\s]{7,20}$/;

/** "My profile": every logged-in role can see and edit their name and contact number. */
export function ProfilePage() {
  const { user, refreshProfile } = useAuth();
  const [fullName, setFullName] = useState(user?.fullName ?? '');
  const [contactNumber, setContactNumber] = useState(user?.contactNumber ?? '');
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [saved, setSaved] = useState(false);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    setFullName(user?.fullName ?? '');
    setContactNumber(user?.contactNumber ?? '');
  }, [user?.fullName, user?.contactNumber]);

  if (!user) return null;

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setSaved(false);
    setError(null);
    const errors: Record<string, string> = {};
    if (!fullName.trim()) errors.fullName = 'Enter your full name.';
    else if (fullName.trim().length > 150) errors.fullName = 'Name can be at most 150 characters.';
    if (contactNumber.trim() && !PHONE_RULE.test(contactNumber.trim())) {
      errors.contactNumber = 'Use 7-20 digits; spaces, + ( ) and - are allowed.';
    }
    setFieldErrors(errors);
    if (Object.keys(errors).length > 0) return;
    setBusy(true);
    try {
      await api.put<UserProfile>('/api/users/me', { fullName: fullName.trim(), contactNumber: contactNumber.trim() || undefined });
      await refreshProfile();
      setSaved(true);
    } catch (e) {
      if (e instanceof ApiError) {
        setFieldErrors(e.fieldErrors ?? {});
        setError(e.message);
      } else {
        setError('Could not save your profile.');
      }
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <h1>My profile</h1>
      <div className="card">
        <p>
          <span className="badge">{roleLabel(user.role)}</span> <StatusBadge status={user.accountStatus} />
          {user.createdAt ? <span className="muted small"> Member since {formatDate(user.createdAt)}</span> : null}
        </p>
        <ErrorBanner message={error} />
        {saved && <InfoBanner>Your profile was saved.</InfoBanner>}
        <form onSubmit={handleSubmit} className="form" noValidate>
          <label>
            Email (cannot be changed)
            <input value={user.email} readOnly disabled />
          </label>
          <label>
            Full name
            <input value={fullName} onChange={(e) => setFullName(e.target.value)} maxLength={150} required />
            {fieldErrors.fullName && <span className="field-error">{fieldErrors.fullName}</span>}
          </label>
          <label>
            Contact number
            <input value={contactNumber} onChange={(e) => setContactNumber(e.target.value)} inputMode="tel" placeholder="0917 123 4567" />
            {fieldErrors.contactNumber && <span className="field-error">{fieldErrors.contactNumber}</span>}
          </label>
          <button type="submit" className="btn" disabled={busy}>
            {busy ? 'Saving...' : 'Save changes'}
          </button>
        </form>
      </div>
    </>
  );
}
