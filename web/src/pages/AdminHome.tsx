import { Link } from 'react-router-dom';
import { CountTable } from '../components/CountTable';
import { ErrorBanner } from '../components/ErrorBanner';
import { InfoBanner } from '../components/InfoBanner';
import { Spinner } from '../components/Spinner';
import { StatCard } from '../components/StatCard';
import { useApi } from '../hooks/useApi';
import { useAuth } from '../hooks/useAuth';
import { api } from '../services/api';
import type { AdminDashboard } from '../types/api';
import { formatDate } from '../utils/format';

export function AdminHome() {
  const { user } = useAuth();
  const dashboard = useApi(() => api.get<AdminDashboard>('/api/admin/dashboard'));

  return (
    <>
      <h1>Administrator dashboard</h1>
      <p className="muted">Signed in as {user?.fullName}.</p>
      <ErrorBanner message={dashboard.error} />
      {dashboard.loading && <Spinner />}
      {dashboard.data && (
        <>
          {dashboard.data.pendingLandlordVerifications > 0 && (
            <InfoBanner tone="warning">
              {dashboard.data.pendingLandlordVerifications} landlord verification request(s) are waiting for review. <Link to="/admin/landlords">Review now</Link>
            </InfoBanner>
          )}
          {(dashboard.data.listingsByStatus.PENDING ?? 0) > 0 && (
            <InfoBanner tone="warning">
              {dashboard.data.listingsByStatus.PENDING} listing(s) are waiting for approval. <Link to="/admin/listings">Review now</Link>
            </InfoBanner>
          )}
          {(dashboard.data.reportsByStatus.OPEN ?? 0) > 0 && (
            <InfoBanner tone="warning">
              {dashboard.data.reportsByStatus.OPEN} open report(s). <Link to="/admin/reports">Review now</Link>
            </InfoBanner>
          )}
          <div className="stat-grid">
            <StatCard label="Students" value={dashboard.data.usersByRole.STUDENT ?? 0} />
            <StatCard label="Landlords" value={dashboard.data.usersByRole.LANDLORD ?? 0} />
            <StatCard label="Approved listings" value={dashboard.data.listingsByStatus.APPROVED ?? 0} />
            <StatCard label="Open reports" value={dashboard.data.reportsByStatus.OPEN ?? 0} />
          </div>
          <div className="card-grid">
            <CountTable title="Listings" counts={dashboard.data.listingsByStatus} />
            <CountTable title="Reservations" counts={dashboard.data.reservationsByStatus} />
            <CountTable title="Users by status" counts={dashboard.data.usersByStatus} />
            <CountTable title="Reports" counts={dashboard.data.reportsByStatus} />
          </div>
          <p className="muted">Updated {formatDate(dashboard.data.generatedAt)}.</p>
        </>
      )}
    </>
  );
}
