import { useState } from 'react';
import { ErrorBanner } from '../../components/ErrorBanner';
import { Spinner } from '../../components/Spinner';
import { StatusBadge } from '../../components/StatusBadge';
import { Tabs } from '../../components/Tabs';
import { useApi } from '../../hooks/useApi';
import { api } from '../../services/api';
import type { Reservation } from '../../types/api';
import { formatDate, formatPeso } from '../../utils/format';

const TABS = [
  { value: '', label: 'All' },
  { value: 'PENDING', label: 'Pending' },
  { value: 'APPROVED', label: 'Approved' },
  { value: 'COMPLETED', label: 'Completed' },
  { value: 'DECLINED', label: 'Declined' },
  { value: 'CANCELLED', label: 'Cancelled' },
];

/** Read-only view of the newest reservations across every listing. */
export function AdminReservationsPage() {
  const [status, setStatus] = useState('');
  const list = useApi(() => api.get<Reservation[]>('/api/admin/reservations', { status, limit: 100 }), [status]);
  const items = list.data ?? [];
  return (
    <>
      <h1>Reservations</h1>
      <p className="muted">The newest 100 requests across all boarding houses. Landlords and students manage their own; this is for monitoring.</p>
      <Tabs label="Filter reservations by status" options={TABS} value={status} onChange={setStatus} />
      <ErrorBanner message={list.error} />
      {list.loading && !list.data && <Spinner />}
      {list.data && items.length === 0 && <p className="muted">No reservations here.</p>}
      {items.length > 0 && (
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Boarding house</th>
                <th>Room</th>
                <th>Student</th>
                <th>Price</th>
                <th>Status</th>
                <th>Requested</th>
              </tr>
            </thead>
            <tbody>
              {items.map((r) => (
                <tr key={r.id}>
                  <td>{r.boardingHouseName}</td>
                  <td>{r.roomLabel}</td>
                  <td>{r.studentName ?? '-'}</td>
                  <td>{formatPeso(r.monthlyPrice)}</td>
                  <td>
                    <StatusBadge status={r.status} />
                  </td>
                  <td>{formatDate(r.createdAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}
