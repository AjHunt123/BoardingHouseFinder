import { useState, type FormEvent } from 'react';
import { api } from '../services/api';
import type { ReportRequestBody } from '../types/api';
import { ErrorBanner } from './ErrorBanner';

interface Props {
  targetType: 'LISTING' | 'REVIEW';
  targetId: string;
  onClose: () => void;
  onSent: () => void;
}

const REASONS = ['Fake or misleading photos', 'Wrong price or information', 'Scam or suspicious', 'Offensive content', 'Other'];

/** A small form shown in the page. An administrator reviews every report. */
export function ReportDialog({ targetType, targetId, onClose, onSent }: Props) {
  const [reason, setReason] = useState(REASONS[0]);
  const [details, setDetails] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const body: ReportRequestBody = { targetType, targetId, reason, details: details.trim() || undefined };
      await api.post('/api/reports', body);
      onSent();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not send the report.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="card form report-form" onSubmit={submit} aria-label={`Report this ${targetType.toLowerCase()}`}>
      <h3>Report this {targetType === 'LISTING' ? 'listing' : 'review'}</h3>
      <ErrorBanner message={error} />
      <label>
        Reason
        <select value={reason} onChange={(e) => setReason(e.target.value)}>
          {REASONS.map((r) => (
            <option key={r}>{r}</option>
          ))}
        </select>
      </label>
      <label>
        Details (optional)
        <textarea value={details} onChange={(e) => setDetails(e.target.value)} maxLength={1500} rows={3} />
      </label>
      <div className="row-buttons">
        <button type="submit" className="btn" disabled={busy}>
          {busy ? 'Sending...' : 'Send report'}
        </button>
        <button type="button" className="btn btn-secondary" onClick={onClose}>
          Cancel
        </button>
      </div>
    </form>
  );
}
