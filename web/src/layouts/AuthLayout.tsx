import { Outlet } from 'react-router-dom';
import { Logo } from '../components/Logo';

export function AuthLayout() {
  return (
    <div className="auth-page">
      <div className="auth-card">
        <h1 className="brand"><Logo size={64} /></h1>
        <p className="muted">Find, compare and reserve boarding houses near your campus.</p>
        <Outlet />
      </div>
    </div>
  );
}
