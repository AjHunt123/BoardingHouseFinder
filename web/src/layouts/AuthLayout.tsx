import { Outlet } from 'react-router-dom';

export function AuthLayout() {
  return (
    <div className="auth-page">
      <div className="auth-card">
        <h1 className="brand">BoardingHouse Finder</h1>
        <p className="muted">Find, compare and reserve boarding houses near your campus.</p>
        <Outlet />
      </div>
    </div>
  );
}
