import { useMemo, useState } from 'react';
import { ErrorBanner } from '../../components/ErrorBanner';
import { Spinner } from '../../components/Spinner';
import { StatusBadge } from '../../components/StatusBadge';
import { useApi } from '../../hooks/useApi';
import { api } from '../../services/api';
import type { ActivityItem, UserPresence } from '../../types/api';
import { formatDateTime, roleLabelOf, timeAgo } from '../../utils/format';

type Tab = 'users' | 'feed';

/** Who is online right now and what everyone has been doing. Loaded on demand (button) to save Firestore reads. */
export function AdminActivityPage() {
  const [tab, setTab] = useState<Tab>('users');
  const [onlineOnly, setOnlineOnly] = useState(false);
  const [text, setText] = useState('');
  const [selected, setSelected] = useState<UserPresence | null>(null);

  const presence = useApi(() => api.get<UserPresence[]>('/api/admin/presence'), []);
  const feed = useApi(() => (tab === 'feed' ? api.get<ActivityItem[]>('/api/admin/activity', { limit: 100 }) : Promise.resolve([] as ActivityItem[])), [tab]);
  const history = useApi(
    () => (selected ? api.get<ActivityItem[]>(`/api/admin/activity/users/${selected.uid}`, { limit: 50 }) : Promise.resolve([] as ActivityItem[])),
    [selected?.uid],
  );

  const users = presence.data ?? [];
  const onlineCount = users.filter((u) => u.online).length;
  const shown = useMemo(() => {
    const q = text.trim().toLowerCase();
    return users.filter((u) => (!onlineOnly || u.online) && (!q || u.fullName.toLowerCase().includes(q) || u.email.toLowerCase().includes(q)));
  }, [users, onlineOnly, text]);

  function refresh() {
    presence.reload();
    if (tab === 'feed') feed.reload();
    if (selected) history.reload();
  }

  return (
    <>
      <div className="page-head">
        <h1>User activity</h1>
        <button type="button" className="btn btn-small" onClick={refresh}>
          Refresh
        </button>
      </div>
      <p className="muted small">
        A person counts as online while their app is open and logged in (checked every 2 minutes). Press Refresh to update.
      </p>
      <div className="tabs" role="tablist">
        <button type="button" role="tab" aria-selected={tab === 'users'} className={tab === 'users' ? 'tab tab-active' : 'tab'} onClick={() => setTab('users')}>
          Users ({onlineCount} online)
        </button>
        <button type="button" role="tab" aria-selected={tab === 'feed'} className={tab === 'feed' ? 'tab tab-active' : 'tab'} onClick={() => setTab('feed')}>
          Recent activity
        </button>
      </div>
      <ErrorBanner message={presence.error ?? feed.error} />

      {tab === 'users' && (
        <>
          <div className="filter-row">
            <input value={text} onChange={(e) => setText(e.target.value)} placeholder="Name or email" aria-label="Search by name or email" />
            <label className="small">
              <input type="checkbox" checked={onlineOnly} onChange={(e) => setOnlineOnly(e.target.checked)} /> Online only
            </label>
          </div>
          {presence.loading && !presence.data && <Spinner />}
          <ul className="reservation-list">
            {shown.map((u) => (
              <li key={u.uid} className="card">
                <div className="page-head">
                  <div>
                    <h3>
                      <span className={u.online ? 'dot dot-online' : 'dot dot-offline'} aria-hidden="true" /> {u.fullName}
                    </h3>
                    <p className="muted">
                      {u.email} · {roleLabelOf(u.role)}
                    </p>
                  </div>
                  <div>
                    <strong>{u.online ? 'Online' : 'Offline'}</strong>
                    {u.accountStatus !== 'ACTIVE' && <StatusBadge status={u.accountStatus} />}
                  </div>
                </div>
                <p className="small muted">
                  {u.online ? 'Active now' : `Last seen ${timeAgo(u.lastSeen)}`}
                  {u.lastLoginAt ? ` · Last login ${formatDateTime(u.lastLoginAt)}` : ''}
                </p>
                <div className="row-buttons">
                  <button type="button" className="btn btn-secondary btn-small" onClick={() => setSelected(selected?.uid === u.uid ? null : u)}>
                    {selected?.uid === u.uid ? 'Hide activity' : 'View activity'}
                  </button>
                </div>
                {selected?.uid === u.uid && (
                  <div>
                    {history.loading && <Spinner />}
                    <ErrorBanner message={history.error} />
                    {history.data && history.data.length === 0 && <p className="small muted">No activity recorded yet.</p>}
                    <ul className="activity-list">
                      {(history.data ?? []).map((a) => (
                        <li key={a.id}>
                          <span>{a.action}</span> <span className="muted small">{formatDateTime(a.timestamp)}</span>
                        </li>
                      ))}
                    </ul>
                  </div>
                )}
              </li>
            ))}
          </ul>
          {presence.data && shown.length === 0 && <p className="muted">No users match.</p>}
        </>
      )}

      {tab === 'feed' && (
        <>
          {feed.loading && !feed.data && <Spinner />}
          {feed.data && feed.data.length === 0 && <p className="muted">Nothing has happened yet.</p>}
          <ul className="activity-list card">
            {(feed.data ?? []).map((a) => (
              <li key={a.id}>
                <strong>{a.email ?? a.uid}</strong>
                {a.role ? ` (${roleLabelOf(a.role)})` : ''}: {a.action} <span className="muted small">{formatDateTime(a.timestamp)}</span>
              </li>
            ))}
          </ul>
        </>
      )}
    </>
  );
}
