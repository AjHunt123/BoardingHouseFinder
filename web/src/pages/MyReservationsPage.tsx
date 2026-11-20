import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { ErrorBanner } from '../components/ErrorBanner';
import { InfoBanner } from '../components/InfoBanner';
import { Spinner } from '../components/Spinner';
import { StarInput } from '../components/StarRating';
import { StatusBadge } from '../components/StatusBadge';
import { useApi } from '../hooks/useApi';
import { api } from '../services/api';
import type { Reservation } from '../types/api';
import { formatDate, formatPeso } from '../utils/format';

export function MyReservationsPage() {
  const reservations = useApi(() => api.get<Reservation[]>('/api/reservations/mine'));
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [reviewing, setReviewing] = useState<string | null>(null);
  const [reviewed, setReviewed] = useState<Set<string>>(new Set());

  async function cancel(r: Reservation) {
    const warning =
      r.status === 'APPROVED'
        ? `Cancel your APPROVED stay at ${r.boardingHouseName}? Your slot will be given to someone else.`
        : `Cancel your request for ${r.roomLabel} at ${r.boardingHouseName}?`;
    if (!window.confirm(warning)) return;
    setError(null);
    setSuccess(null);
    try {
      await api.postNoBody(`/api/reservations/${r.id}/cancel`);
      setSuccess('Reservation cancelled.');
      reservations.reload();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not cancel.');
    }
  }

  const items = reservations.data ?? [];
  return (
    <>
      <h1>My reservations</h1>
      <ErrorBanner message={reservations.error ?? error} />
      {success && <InfoBanner tone="success">{success}</InfoBanner>}
      {reservations.loading && !reservations.data && <Spinner />}
      {reservations.data && items.length === 0 && (
        <p className="muted">
          You have no reservations yet. <Link to="/student">Browse listings</Link>
        </p>
      )}
      <ul className="reservation-list">
        {items.map((r) => {
          const canCancel = r.status === 'PENDING' || r.status === 'APPROVED';
          const canReview = (r.status === 'APPROVED' || r.status === 'COMPLETED') && !reviewed.has(r.id);
          return (
            <li key={r.id} className="card">
              <div className="page-head">
                <div>
                  <h3>
                    <Link to={`/student/listings/${r.boardingHouseId}`}>{r.boardingHouseName}</Link>
                  </h3>
                  <p className="muted">
                    {r.roomLabel} · {formatPeso(r.monthlyPrice)}/month
                    {r.moveInDate ? ` · move-in ${formatDate(r.moveInDate)}` : ''}
                  </p>
                </div>
                <StatusBadge status={r.status} />
              </div>
              {r.message && <p className="small">Your message: {r.message}</p>}
              {r.decisionNote && <p className="small">Landlord's note: {r.decisionNote}</p>}
              <p className="small muted">Requested {formatDate(r.createdAt)}</p>
              <div className="row-buttons">
                {canCancel && (
                  <button type="button" className="btn btn-secondary btn-small" onClick={() => cancel(r)}>
                    Cancel
                  </button>
                )}
                {canReview && reviewing !== r.id && (
                  <button type="button" className="btn btn-small" onClick={() => setReviewing(r.id)}>
                    Write a review
                  </button>
                )}
              </div>
              {reviewing === r.id && (
                <ReviewForm
                  reservationId={r.id}
                  onCancel={() => setReviewing(null)}
                  onDone={(message) => {
                    setReviewing(null);
                    setReviewed((s) => new Set(s).add(r.id));
                    setSuccess(message);
                  }}
                />
              )}
            </li>
          );
        })}
      </ul>
    </>
  );
}

function ReviewForm({ reservationId, onCancel, onDone }: { reservationId: string; onCancel: () => void; onDone: (message: string) => void }) {
  const [rating, setRating] = useState(0);
  const [text, setText] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (rating === 0) {
      setError('Choose 1 to 5 stars.');
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await api.post('/api/reviews', { reservationId, rating, reviewText: text.trim() || undefined });
      onDone('Thank you! Your review is now visible on the listing.');
    } catch (e) {
      const message = e instanceof Error ? e.message : 'Could not save the review.';
      if (message.includes('already reviewed')) onDone('You already reviewed this stay.');
      else setError(message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="form review-form" onSubmit={submit} aria-label="Write a review">
      <ErrorBanner message={error} />
      <StarInput value={rating} onChange={setRating} />
      <label>
        Your review (optional)
        <textarea rows={3} maxLength={1500} value={text} onChange={(e) => setText(e.target.value)} />
      </label>
      <div className="row-buttons">
        <button type="submit" className="btn btn-small" disabled={busy}>
          {busy ? 'Saving...' : 'Post review'}
        </button>
        <button type="button" className="btn btn-secondary btn-small" onClick={onCancel}>
          Cancel
        </button>
      </div>
    </form>
  );
}
