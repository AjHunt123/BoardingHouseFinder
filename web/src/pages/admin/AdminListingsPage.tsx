import { useState } from 'react';
import { ErrorBanner } from '../../components/ErrorBanner';
import { InfoBanner } from '../../components/InfoBanner';
import { LocationDialog } from '../../components/LocationDialog';
import { ReasonBox } from '../../components/ReasonBox';
import { Spinner } from '../../components/Spinner';
import { StatusBadge } from '../../components/StatusBadge';
import { Tabs } from '../../components/Tabs';
import { useApi } from '../../hooks/useApi';
import { api } from '../../services/api';
import type { ListingDetail } from '../../types/api';
import { amenityLabel, formatPeso, roomTypeLabel } from '../../utils/format';

const TABS = [
  { value: 'PENDING', label: 'Waiting for review' },
  { value: 'APPROVED', label: 'Approved' },
  { value: 'REJECTED', label: 'Rejected' },
  { value: 'SUSPENDED', label: 'Suspended' },
  { value: 'DRAFT', label: 'Drafts' },
  { value: 'ARCHIVED', label: 'Archived' },
];

type Action = 'approve' | 'reject' | 'suspend' | 'reinstate';

export function AdminListingsPage() {
  const [status, setStatus] = useState('PENDING');
  const listings = useApi(() => api.get<ListingDetail[]>('/api/admin/listings', { status }), [status]);
  const [asking, setAsking] = useState<{ id: string; action: 'reject' | 'suspend' } | null>(null);
  const [mapFor, setMapFor] = useState<ListingDetail | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);

  async function run(l: ListingDetail, action: Action, reason?: string) {
    setError(null);
    setSuccess(null);
    setBusyId(l.id);
    try {
      await api.post(`/api/admin/listings/${l.id}/${action}`, reason !== undefined ? { reason } : undefined);
      const done = { approve: 'approved', reject: 'rejected', suspend: 'suspended', reinstate: 'reinstated' }[action];
      setSuccess(`${l.name} was ${done}. The landlord has been notified.`);
      setAsking(null);
      listings.reload();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'The action failed.');
      listings.reload();
    } finally {
      setBusyId(null);
    }
  }

  const items = listings.data ?? [];
  return (
    <>
      <h1>Listings</h1>
      <Tabs label="Filter listings by status" options={TABS} value={status} onChange={setStatus} />
      <ErrorBanner message={listings.error ?? error} />
      {success && <InfoBanner tone="success">{success}</InfoBanner>}
      {listings.loading && !listings.data && <Spinner />}
      {listings.data && items.length === 0 && <p className="muted">No listings here.</p>}
      <ul className="reservation-list">
        {items.map((l) => (
          <li key={l.id} className="card">
            <div className="page-head">
              <div>
                <h3>{l.name}</h3>
                <p className="muted">
                  {l.addressLine}, {l.city}
                </p>
              </div>
              <StatusBadge status={l.status} />
            </div>
            {l.photos.length > 0 ? (
              <div className="photo-strip">
                {l.photos.map((p, i) => (
                  <a key={p + i} href={p} target="_blank" rel="noreferrer">
                    <img src={p} alt={`Photo ${i + 1} of ${l.name}`} loading="lazy" />
                  </a>
                ))}
              </div>
            ) : (
              <p className="small">No photos.</p>
            )}
            {l.description && <p className="small">{l.description}</p>}
            <p className="small">
              <strong>Rooms:</strong>{' '}
              {l.rooms.length === 0 ? 'none' : l.rooms.map((r) => `${r.label} (${roomTypeLabel(r.roomType)}, ${formatPeso(r.monthlyPrice)}, ${r.totalSlots} slot/s)`).join(' · ')}
            </p>
            {l.amenities.length > 0 && (
              <p className="small">
                <strong>Amenities:</strong> {l.amenities.map((a) => a.name ?? amenityLabel(a.id)).join(', ')}
              </p>
            )}
            {l.houseRules && (
              <p className="small">
                <strong>House rules:</strong> {l.houseRules}
              </p>
            )}
            {l.rejectionReason && <p className="small">Reason on file: {l.rejectionReason}</p>}
            <div className="row-buttons">
              <button type="button" className="btn btn-secondary btn-small" onClick={() => setMapFor(l)}>
                📍 Check location
              </button>
              {l.status === 'PENDING' && asking?.id !== l.id && (
                <>
                  <button type="button" className="btn btn-small" disabled={busyId === l.id} onClick={() => run(l, 'approve')}>
                    Approve
                  </button>
                  <button type="button" className="btn btn-secondary btn-small" onClick={() => setAsking({ id: l.id, action: 'reject' })}>
                    Reject
                  </button>
                </>
              )}
              {l.status === 'APPROVED' && asking?.id !== l.id && (
                <button type="button" className="btn btn-secondary btn-small" onClick={() => setAsking({ id: l.id, action: 'suspend' })}>
                  Suspend
                </button>
              )}
              {l.status === 'SUSPENDED' && (
                <button type="button" className="btn btn-small" disabled={busyId === l.id} onClick={() => run(l, 'reinstate')}>
                  Reinstate
                </button>
              )}
            </div>
            {asking?.id === l.id && (
              <ReasonBox
                label={asking.action === 'reject' ? 'Why is it rejected? The landlord will read this.' : 'Why is it suspended? The landlord will read this.'}
                confirmLabel={asking.action === 'reject' ? 'Confirm reject' : 'Confirm suspend'}
                busy={busyId === l.id}
                onConfirm={(reason) => run(l, asking.action, reason)}
                onCancel={() => setAsking(null)}
              />
            )}
          </li>
        ))}
      </ul>
      {mapFor && (
        <LocationDialog
          listing={{ ...mapFor, minPrice: mapFor.minPrice, totalAvailableSlots: mapFor.totalAvailableSlots }}
          radiusM={mapFor.geofenceRadiusM}
          onClose={() => setMapFor(null)}
        />
      )}
    </>
  );
}
