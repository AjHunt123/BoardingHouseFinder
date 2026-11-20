import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../services/api';

const POLL_MILLIS = 30_000;

/** Link to the notifications page with the number of unread ones (checked every 30 seconds). */
export function NotificationBell() {
  const [unread, setUnread] = useState(0);

  useEffect(() => {
    let active = true;
    const check = () =>
      api
        .get<{ unread: number }>('/api/notifications/unread-count')
        .then((result) => active && setUnread(result.unread))
        .catch(() => undefined);
    check();
    const timer = window.setInterval(check, POLL_MILLIS);
    return () => {
      active = false;
      window.clearInterval(timer);
    };
  }, []);

  return (
    <Link to="/notifications" className="bell" aria-label={`Notifications, ${unread} unread`}>
      <span aria-hidden="true">🔔</span>
      {unread > 0 && <span className="bell-count">{unread > 99 ? '99+' : unread}</span>}
    </Link>
  );
}
