import { useState } from 'react';
import { ErrorBanner } from '../../components/ErrorBanner';
import { InfoBanner } from '../../components/InfoBanner';
import { ReasonBox } from '../../components/ReasonBox';
import { Spinner } from '../../components/Spinner';
import { StatusBadge } from '../../components/StatusBadge';
import { Tabs } from '../../components/Tabs';
import { useApi } from '../../hooks/useApi';
import { api } from '../../services/api';
import type { AdminVerification } from '../../types/api';
import { formatDate } from '../../utils/format';

const TABS = [
  { value: 'PENDING', label: 'Waiting for review' },
  { value: 'VERIFIED', label: 'Verified' },
  { value: 'REJECTED', label: 'Rejected' },
];

export function AdminLandlordsPage() {
  const [status, setStatus] = useState('PENDING');
  const requests = useApi(() => api.get<AdminVerification[]>('/api/admin/landlords', { status }), [status]);
  const [rejecting, setRejecting] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);

  async function decide(v: AdminVerification, action: 'verify' | 'reject', reason?: string) {
    setError(null);
    setSuccess(null);
    setBusyId(v.id);
    try {
      await api.post(`/api/admin/landlords/${v.landlordId}/${action}`, reason !== undefined ? { reason } : undefined);
      setSuccess(action === 'verify' ? `${v.landlordName} is now verified and can submit listings.` : `${v.landlordName} was rejected.`);
      setRejecting(null);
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
      <h1>Landlord verification</h1>
      <p className="muted">Open the ID photo and check that the person is a real landlord before approving.</p>
      <Tabs label="Filter by status" options={TABS} value={status} onChange={setStatus} />
      <ErrorBanner message={requests.error ?? error} />
      {success && <InfoBanner tone="success">{success}</InfoBanner>}
      {requests.loading && !requests.data && <Spinner />}
      {requests.data && items.length === 0 && <p className="muted">Nothing here.</p>}
      <ul className="reservation-list">
        {items.map((v) => (
          <li key={v.id} className="card">
            <div className="page-head">
              <div>
                <h3>{v.landlordName}</h3>
                <p className="muted">{v.landlordEmail}</p>
              </div>
              <StatusBadge status={v.status} />
            </div>
            <p className="small">
              <a href={v.idDocumentUrl} target="_blank" rel="noreferrer">
                Open ID document
              </a>
              {v.ownershipDocumentUrl && (
                <>
                  {' · '}
                  <a href={v.ownershipDocumentUrl} target="_blank" rel="noreferrer">
                    Open proof of ownership
                  </a>
                </>
              )}
            </p>
            {v.notes && <p className="small">Landlord's note: {v.notes}</p>}
            {v.remarks && <p className="small">Decision note: {v.remarks}</p>}
            <p className="small muted">Sent {formatDate(v.createdAt)}</p>
            {v.status === 'PENDING' && rejecting !== v.id && (
              <div className="row-buttons">
                <button type="button" className="btn btn-small" disabled={busyId === v.id} onClick={() => decide(v, 'verify')}>
                  Verify
                </button>
                <button type="button" className="btn btn-secondary btn-small" onClick={() => setRejecting(v.id)}>
                  Reject
                </button>
              </div>
            )}
            {rejecting === v.id && (
              <ReasonBox label="Why is it rejected? The landlord will read this." confirmLabel="Confirm reject" busy={busyId === v.id} onConfirm={(r) => decide(v, 'reject', r)} onCancel={() => setRejecting(null)} />
            )}
          </li>
        ))}
      </ul>
    </>
  );
}
