import { useState } from 'react';
import { Link } from 'react-router-dom';
import { ErrorBanner } from '../../components/ErrorBanner';
import { InfoBanner } from '../../components/InfoBanner';
import { Spinner } from '../../components/Spinner';
import { StatusBadge } from '../../components/StatusBadge';
import { useApi } from '../../hooks/useApi';
import { useAuth } from '../../hooks/useAuth';
import { api } from '../../services/api';
import type { ListingDetail } from '../../types/api';
import { formatPeso } from '../../utils/format';

/** Why a listing cannot be sent for approval yet, or null when it can. */
export function submitBlocker(listing: ListingDetail, verified: boolean): string | null {
  if (!verified) return 'Your landlord account must be verified before you can submit.';
  if (listing.photos.length < 3) return `Add at least 3 photos (you have ${listing.photos.length}).`;
  if (listing.rooms.length < 1) return 'Add at least one room type.';
  return null;
}

const HELP: Record<string, string> = {
  DRAFT: 'Only you can see this. Finish it and send it for approval.',
  PENDING: 'Waiting for an administrator to check it.',
  APPROVED: 'Live: students can find and reserve it.',
  REJECTED: 'Not approved. Fix the problem below and submit again.',
  SUSPENDED: 'Hidden by an administrator.',
  ARCHIVED: 'Archived: hidden from students.',
};

export function MyListingsPage() {
  const { user } = useAuth();
  const listings = useApi(() => api.get<ListingDetail[]>('/api/landlord/listings'));
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const verified = user?.landlordVerificationStatus === 'VERIFIED';

  async function act(listing: ListingDetail, action: 'submit' | 'archive') {
    if (action === 'archive' && !window.confirm(`Archive ${listing.name}? Students will no longer see it.`)) return;
    setError(null);
    setSuccess(null);
    try {
      await api.postNoBody(`/api/landlord/listings/${listing.id}/${action}`);
      setSuccess(action === 'submit' ? `${listing.name} was sent for approval.` : `${listing.name} was archived.`);
      listings.reload();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'The action failed.');
    }
  }

  const items = listings.data ?? [];
  return (
    <>
      <div className="page-head">
        <h1>My listings</h1>
        <Link to="/landlord/listings/new" className="btn">
          + New listing
        </Link>
      </div>
      {!verified && (
        <InfoBanner tone="warning">
          You can prepare listings now, but you can only submit them once you are verified.{' '}
          <Link to="/landlord/verification">Verification</Link>
        </InfoBanner>
      )}
      <ErrorBanner message={listings.error ?? error} />
      {success && <InfoBanner tone="success">{success}</InfoBanner>}
      {listings.loading && !listings.data && <Spinner />}
      {listings.data && items.length === 0 && <p className="muted">You have no listings yet. Click “New listing” to add your first one.</p>}
      <ul className="reservation-list">
        {items.map((l) => {
          const blocker = submitBlocker(l, verified);
          const canSubmit = l.status === 'DRAFT' || l.status === 'REJECTED';
          const canEdit = l.status !== 'ARCHIVED' && l.status !== 'SUSPENDED';
          return (
            <li key={l.id} className="card">
              <div className="page-head">
                <div>
                  <h3>{l.name}</h3>
                  <p className="muted">
                    {l.addressLine} · {l.photos.length} photo(s) · {l.rooms.length} room type(s)
                    {l.minPrice !== undefined && l.minPrice !== null ? ` · from ${formatPeso(l.minPrice)}/month` : ''}
                  </p>
                </div>
                <StatusBadge status={l.status} />
              </div>
              <p className="small muted">{HELP[l.status]}</p>
              {l.status === 'REJECTED' && l.rejectionReason && <InfoBanner tone="warning">Reason: {l.rejectionReason}</InfoBanner>}
              {canSubmit && blocker && <p className="small">To submit: {blocker}</p>}
              <div className="row-buttons">
                {canEdit && (
                  <Link to={`/landlord/listings/${l.id}`} className="btn btn-secondary btn-small">
                    Edit
                  </Link>
                )}
                {canSubmit && (
                  <button type="button" className="btn btn-small" disabled={blocker !== null} onClick={() => act(l, 'submit')}>
                    Submit for approval
                  </button>
                )}
                {l.status !== 'ARCHIVED' && l.status !== 'SUSPENDED' && (
                  <button type="button" className="btn btn-secondary btn-small" onClick={() => act(l, 'archive')}>
                    Archive
                  </button>
                )}
              </div>
            </li>
          );
        })}
      </ul>
    </>
  );
}
