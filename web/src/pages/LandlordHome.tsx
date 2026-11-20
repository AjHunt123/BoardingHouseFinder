import { CountTable } from '../components/CountTable';
import { ErrorBanner } from '../components/ErrorBanner';
import { InfoBanner } from '../components/InfoBanner';
import { Spinner } from '../components/Spinner';
import { StatCard } from '../components/StatCard';
import { useApi } from '../hooks/useApi';
import { useAuth } from '../hooks/useAuth';
import { api } from '../services/api';
import type { LandlordStats } from '../types/api';

export function LandlordHome() {
  const { user } = useAuth();
  const stats = useApi(() => api.get<LandlordStats>('/api/landlord/stats'));
  const status = user?.landlordVerificationStatus;

  return (
    <>
      <h1>Welcome, {user?.fullName}</h1>
      {status === 'VERIFIED' && <InfoBanner tone="success">Your landlord account is verified. You can submit listings for approval.</InfoBanner>}
      {status === 'PENDING' && (
        <InfoBanner tone="warning">
          Your verification is waiting for an administrator. You can prepare listings now, but you can only submit them once you are verified.
        </InfoBanner>
      )}
      {status === 'REJECTED' && (
        <InfoBanner tone="warning">Your verification was rejected. You can send new documents from the verification page (coming in the next steps).</InfoBanner>
      )}
      <ErrorBanner message={stats.error} />
      {stats.loading && <Spinner />}
      {stats.data && (
        <>
          <div className="stat-grid">
            <StatCard label="Free slots" value={`${stats.data.availableSlots} / ${stats.data.totalSlots}`} />
            <StatCard label="Average rating" value={stats.data.totalReviews ? stats.data.averageRating.toFixed(1) : '-'} />
            <StatCard label="Reviews" value={stats.data.totalReviews} />
          </div>
          <div className="card-grid">
            <CountTable title="My listings" counts={stats.data.listingsByStatus} />
            <CountTable title="Reservations" counts={stats.data.reservationsByStatus} />
          </div>
        </>
      )}
    </>
  );
}
