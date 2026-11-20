import { Link } from 'react-router-dom';

export function NotFoundPage() {
  return (
    <div className="auth-page">
      <div className="auth-card">
        <h1>Page not found</h1>
        <p className="muted">That page does not exist.</p>
        <Link to="/">Go to the home page</Link>
      </div>
    </div>
  );
}
