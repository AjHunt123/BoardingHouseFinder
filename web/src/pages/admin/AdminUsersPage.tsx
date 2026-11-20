import { useState, type FormEvent } from 'react';
import { ErrorBanner } from '../../components/ErrorBanner';
import { InfoBanner } from '../../components/InfoBanner';
import { ReasonBox } from '../../components/ReasonBox';
import { Spinner } from '../../components/Spinner';
import { StatusBadge } from '../../components/StatusBadge';
import { useApi } from '../../hooks/useApi';
import { api } from '../../services/api';
import type { AdminUser } from '../../types/api';
import { formatDate, roleLabelOf } from '../../utils/format';

export function AdminUsersPage() {
  const [role, setRole] = useState('');
  const [status, setStatus] = useState('');
  const [text, setText] = useState('');
  const [q, setQ] = useState('');
  const users = useApi(() => api.get<AdminUser[]>('/api/admin/users', { role, status, q }), [role, status, q]);
  const [asking, setAsking] = useState<{ uid: string; action: 'suspend' | 'deactivate' } | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);

  async function run(u: AdminUser, action: 'suspend' | 'deactivate' | 'reactivate', reason?: string) {
    setError(null);
    setSuccess(null);
    setBusyId(u.uid);
    try {
      await api.post(`/api/admin/users/${u.uid}/${action}`, reason !== undefined ? { reason } : undefined);
      setSuccess(action === 'reactivate' ? `${u.fullName} can log in again.` : `${u.fullName} was ${action === 'suspend' ? 'suspended' : 'deactivated'} and is logged out.`);
      setAsking(null);
      users.reload();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'The action failed.');
    } finally {
      setBusyId(null);
    }
  }

  function search(event: FormEvent) {
    event.preventDefault();
    setQ(text.trim());
  }

  const items = users.data ?? [];
  return (
    <>
      <h1>Users</h1>
      <form className="filter-row" onSubmit={search} aria-label="Find users">
        <input value={text} onChange={(e) => setText(e.target.value)} placeholder="Name or email" aria-label="Search by name or email" />
        <select value={role} onChange={(e) => setRole(e.target.value)} aria-label="Role">
          <option value="">All roles</option>
          <option value="STUDENT">Students</option>
          <option value="LANDLORD">Landlords</option>
          <option value="ADMIN">Admins</option>
        </select>
        <select value={status} onChange={(e) => setStatus(e.target.value)} aria-label="Account status">
          <option value="">Any status</option>
          <option value="ACTIVE">Active</option>
          <option value="SUSPENDED">Suspended</option>
          <option value="DEACTIVATED">Deactivated</option>
        </select>
        <button type="submit" className="btn btn-small">
          Search
        </button>
      </form>
      <ErrorBanner message={users.error ?? error} />
      {success && <InfoBanner tone="success">{success}</InfoBanner>}
      {users.loading && !users.data && <Spinner />}
      {users.data && <p className="muted small">{items.length} user(s){items.length >= 500 ? ' (showing the first 500)' : ''}</p>}
      <ul className="reservation-list">
        {items.map((u) => (
          <li key={u.uid} className="card">
            <div className="page-head">
              <div>
                <h3>{u.fullName}</h3>
                <p className="muted">
                  {u.email} · {roleLabelOf(u.role)}
                  {u.role === 'LANDLORD' && u.landlordVerificationStatus ? ` · ${u.landlordVerificationStatus.toLowerCase()}` : ''}
                </p>
              </div>
              <StatusBadge status={u.accountStatus} />
            </div>
            {u.statusNote && <p className="small">Note: {u.statusNote}</p>}
            <p className="small muted">Joined {formatDate(u.createdAt)}</p>
            {u.role !== 'ADMIN' && asking?.uid !== u.uid && (
              <div className="row-buttons">
                {u.accountStatus === 'ACTIVE' ? (
                  <>
                    <button type="button" className="btn btn-secondary btn-small" onClick={() => setAsking({ uid: u.uid, action: 'suspend' })}>
                      Suspend
                    </button>
                    <button type="button" className="btn btn-secondary btn-small" onClick={() => setAsking({ uid: u.uid, action: 'deactivate' })}>
                      Deactivate
                    </button>
                  </>
                ) : (
                  <button type="button" className="btn btn-small" disabled={busyId === u.uid} onClick={() => run(u, 'reactivate')}>
                    Reactivate
                  </button>
                )}
              </div>
            )}
            {asking?.uid === u.uid && (
              <ReasonBox
                label={`Why is this account ${asking.action === 'suspend' ? 'suspended' : 'deactivated'}?`}
                confirmLabel={asking.action === 'suspend' ? 'Confirm suspend' : 'Confirm deactivate'}
                busy={busyId === u.uid}
                onConfirm={(reason) => run(u, asking.action, reason)}
                onCancel={() => setAsking(null)}
              />
            )}
          </li>
        ))}
      </ul>
    </>
  );
}
