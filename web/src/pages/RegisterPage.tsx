import { useState, type FormEvent } from 'react';
import { Link, Navigate } from 'react-router-dom';
import { ErrorBanner } from '../components/ErrorBanner';
import { PasswordInput } from '../components/PasswordInput';
import { useAuth } from '../hooks/useAuth';
import { ApiError } from '../services/api';
import { homePathFor } from '../utils/roles';

const PASSWORD_RULE = /^(?=.*[A-Za-z])(?=.*\d).{8,64}$/;

export function RegisterPage() {
  const { register, user } = useAuth();
  const [role, setRole] = useState<'STUDENT' | 'LANDLORD'>('STUDENT');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [contactNumber, setContactNumber] = useState('');
  const [password, setPassword] = useState('');
  const [confirm, setConfirm] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [busy, setBusy] = useState(false);

  if (user) return <Navigate to={homePathFor(user.role)} replace />;

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    if (!PASSWORD_RULE.test(password)) {
      setFieldErrors({ password: 'Use 8-64 characters with at least one letter and one number.' });
      return;
    }
    if (password !== confirm) {
      setFieldErrors({ confirm: 'The two passwords do not match.' });
      return;
    }
    setFieldErrors({});
    setBusy(true);
    try {
      await register({ role, fullName: fullName.trim(), email: email.trim(), contactNumber: contactNumber.trim() || undefined, password });
    } catch (e) {
      if (e instanceof ApiError) {
        setFieldErrors(e.fieldErrors ?? {});
        setError(e.message);
      } else {
        setError(e instanceof Error ? e.message : 'Could not create the account.');
      }
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <h2>Create an account</h2>
      <ErrorBanner message={error} />
      <form onSubmit={handleSubmit} className="form">
        <fieldset className="role-choice">
          <legend>I am a...</legend>
          <label>
            <input type="radio" name="role" checked={role === 'STUDENT'} onChange={() => setRole('STUDENT')} /> Student looking for a room
          </label>
          <label>
            <input type="radio" name="role" checked={role === 'LANDLORD'} onChange={() => setRole('LANDLORD')} /> Landlord with a boarding house
          </label>
        </fieldset>
        <label>
          Full name
          <input value={fullName} onChange={(e) => setFullName(e.target.value)} maxLength={150} required />
          {fieldErrors.fullName && <span className="field-error">{fieldErrors.fullName}</span>}
        </label>
        <label>
          Email
          <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
          {fieldErrors.email && <span className="field-error">{fieldErrors.email}</span>}
        </label>
        <label>
          Contact number (optional)
          <input value={contactNumber} onChange={(e) => setContactNumber(e.target.value)} inputMode="tel" placeholder="09171234567" />
          {fieldErrors.contactNumber && <span className="field-error">{fieldErrors.contactNumber}</span>}
        </label>
        <PasswordInput label="Password" value={password} onChange={setPassword} autoComplete="new-password" error={fieldErrors.password} />
        <PasswordInput label="Confirm password" value={confirm} onChange={setConfirm} autoComplete="new-password" error={fieldErrors.confirm} />
        <button type="submit" className="btn" disabled={busy}>
          {busy ? 'Creating account...' : 'Create account'}
        </button>
      </form>
      <p className="muted">
        Already have an account? <Link to="/login">Log in</Link>
      </p>
    </>
  );
}
