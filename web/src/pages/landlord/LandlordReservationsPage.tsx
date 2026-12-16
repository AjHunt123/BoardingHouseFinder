import { useState } from 'react';
import { ErrorBanner } from '../../components/ErrorBanner';
import { InfoBanner } from '../../components/InfoBanner';
import { Spinner } from '../../components/Spinner';
import { StatusBadge } from '../../components/StatusBadge';
import { useApi } from '../../hooks/useApi';
import { api } from '../../services/api';
import type { Reservation } from '../../types/api';
import { formatDate, formatPeso } from '../../utils/format';

/** What to tell the landlord about the email copy (sent by the external email service after the decision is saved). */
export function emailNotice(status?: Reservation['emailStatus']): string {
  if (status === 'SENT') return ' An email was sent to the student.';
  if (status === 'FAILED') return ' The email service is not responding, so no email was sent, but the student still got the in-app notification.';
  return '';
}

const FILTERS = [
  { value: 'PENDING', label: 'Waiting for you' },
  { value: 'APPROVED', label: 'Approved' },
  { value: 'COMPLETED', label: 'Completed' },
  { value: 'DECLINED', label: 'Declined' },
  { value: 'CANCELLED', label: 'Cancelled' },
  { value: '', label: 'All' },
];

export function LandlordReservationsPage() {
  const [status, setStatus] = useState('PENDING');
  const requests = useApi(() => api.get<Reservation[]>('/api/landlord/reservations', { status }), [status]);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [declining, setDeclining] = useState<string | null>(null);
  const [note, setNote] = useState('');
  const [busyId, setBusyId] = useState<string | null>(null);

  async function run(r: Reservation, action: 'approve' | 'decline' | 'complete', body?: unknown) {
    setError(null);
    setSuccess(null);
    setBusyId(r.id);
    try {
      const result = await api.post<Reservation>(`/api/landlord/reservations/${r.id}/${action}`, body);
      const who = r.studentName ?? 'the student';
      setSuccess(
        (action === 'approve' ? `Approved ${who}. One slot of ${r.roomLabel} is now taken.` : action === 'decline' ? `Declined ${who}.` : `Marked ${who}'s stay as completed. The slot is free again.`) +
          emailNotice(result?.emailStatus),
      );
      setDeclining(null);
      setNote('');
      requests.reload();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'The action failed.');
      requests.reload();
    } finally {
      setBusyId(null);
    }
  }

  const items = requests.data ?? [];
  return (
    <>
      <h1>Reservation requests</h1>
      <div className="tabs" role="tablist" aria-label="Filter by status">
        {FILTERS.map((f) => (
          <button key={f.value} type="button" role="tab" aria-selected={status === f.value} className={status === f.value ? 'tab tab-active' : 'tab'} onClick={() => setStatus(f.value)}>
            {f.label}
          </button>
        ))}
      </div>
      <ErrorBanner message={requests.error ?? error} />
      {success && <InfoBanner tone="success">{success}</InfoBanner>}
      {requests.loading && !requests.data && <Spinner />}
      {requests.data && items.length === 0 && <p className="muted">Nothing here.</p>}
      <ul className="reservation-list">
        {items.map((r) => (
          <li key={r.id} className="card">
            <div className="page-head">
              <div>
                <h3>{r.studentName ?? 'A student'}</h3>
                <p className="muted">
                  {r.boardingHouseName} · {r.roomLabel} · {formatPeso(r.monthlyPrice)}/month
                  {r.moveInDate ? ` · move-in ${formatDate(r.moveInDate)}` : ''}
                </p>
              </div>
              <StatusBadge status={r.status} />
            </div>
            {r.message && <p className="small">Message: {r.message}</p>}
            {r.status === 'APPROVED' || r.status === 'COMPLETED' ? (
              r.studentContactNumber && <p className="small">Contact number: {r.studentContactNumber}</p>
            ) : (
              <p className="small muted">The student's contact number is shown once you approve.</p>
            )}
            {r.decisionNote && <p className="small">Your note: {r.decisionNote}</p>}
            <p className="small muted">Requested {formatDate(r.createdAt)}</p>

            {r.status === 'PENDING' && declining !== r.id && (
              <div className="row-buttons">
                <button type="button" className="btn btn-small" disabled={busyId === r.id} onClick={() => run(r, 'approve')}>
                  Approve
                </button>
                <button type="button" className="btn btn-secondary btn-small" disabled={busyId === r.id} onClick={() => setDeclining(r.id)}>
                  Decline
                </button>
              </div>
            )}
            {r.status === 'PENDING' && declining === r.id && (
              <div className="form">
                <label>
                  Reason for the student (optional)
                  <textarea value={note} onChange={(e) => setNote(e.target.value)} rows={2} maxLength={500} />
                </label>
                <div className="row-buttons">
                  <button type="button" className="btn btn-small" disabled={busyId === r.id} onClick={() => run(r, 'decline', note.trim() ? { note: note.trim() } : {})}>
                    Confirm decline
                  </button>
                  <button type="button" className="btn btn-secondary btn-small" onClick={() => setDeclining(null)}>
                    Back
                  </button>
                </div>
              </div>
            )}
            {r.status === 'APPROVED' && (
              <div className="row-buttons">
                <button
                  type="button"
                  className="btn btn-secondary btn-small"
                  disabled={busyId === r.id}
                  onClick={() => window.confirm(`Mark ${r.studentName ?? 'this'} stay as completed? The slot becomes free again.`) && run(r, 'complete')}
                >
                  Mark as completed
                </button>
              </div>
            )}
          </li>
        ))}
      </ul>
    </>
  );
}
