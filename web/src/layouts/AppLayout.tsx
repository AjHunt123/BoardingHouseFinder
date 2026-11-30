import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { Logo } from '../components/Logo';
import { NotificationBell } from '../components/NotificationBell';
import { useAuth } from '../hooks/useAuth';
import { navFor, roleLabel } from '../utils/roles';

/** The frame around every page after login: menu for the user's role, notifications, logout. */
export function AppLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  if (!user) return null;

  return (
    <div className="app">
      <header className="topbar">
        <span className="brand"><Logo size={36} /></span>
        <nav className="nav" aria-label="Main">
          {navFor(user.role).map((item) => (
            <NavLink key={item.to} to={item.to} end className={({ isActive }) => (isActive ? 'active' : undefined)}>
              {item.label}
            </NavLink>
          ))}
        </nav>
        <div className="topbar-right">
          <NotificationBell />
          <NavLink to="/profile" className="user-chip" title="My profile">
            {user.fullName} <span className="badge">{roleLabel(user.role)}</span>
          </NavLink>
          <button
            type="button"
            className="btn btn-secondary"
            onClick={async () => {
              await logout();
              navigate('/login');
            }}
          >
            Log out
          </button>
        </div>
      </header>
      <main className="content">
        <Outlet />
      </main>
    </div>
  );
}
