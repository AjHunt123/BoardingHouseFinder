import { useState } from 'react';
import { ErrorBanner } from '../components/ErrorBanner';
import { Spinner } from '../components/Spinner';
import { useApi } from '../hooks/useApi';
import { api } from '../services/api';
import type { NotificationItem } from '../types/api';
import { formatDate } from '../utils/format';

export function NotificationsPage() {
  const notifications = useApi(() => api.get<NotificationItem[]>('/api/notifications'));
  const [actionError, setActionError] = useState<string | null>(null);

  async function run(action: () => Promise<unknown>) {
    setActionError(null);
    try {
      await action();
      notifications.reload();
    } catch (e) {
      setActionError(e instanceof Error ? e.message : 'Something went wrong.');
    }
  }

  const items = notifications.data ?? [];
  const unread = items.filter((n) => !n.read).length;

  return (
    <>
      <div className="page-head">
        <h1>Notifications</h1>
        {unread > 0 && (
          <button type="button" className="btn btn-secondary" onClick={() => run(() => api.postNoBody('/api/notifications/read-all'))}>
            Mark all as read
          </button>
        )}
      </div>
      <ErrorBanner message={notifications.error ?? actionError} />
      {notifications.loading && !notifications.data && <Spinner />}
      {notifications.data && items.length === 0 && <p className="muted">You have no notifications yet.</p>}
      <ul className="notification-list">
        {items.map((item) => (
          <li key={item.id} className={item.read ? 'notification' : 'notification unread'}>
            <div>
              <strong>{item.title}</strong>
              <p>{item.message}</p>
              <small className="muted">{formatDate(item.createdAt)}</small>
            </div>
            {!item.read && (
              <button type="button" className="btn btn-secondary" onClick={() => run(() => api.postNoBody(`/api/notifications/${item.id}/read`))}>
                Mark as read
              </button>
            )}
          </li>
        ))}
      </ul>
    </>
  );
}
