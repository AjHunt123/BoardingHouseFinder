import { Link } from 'react-router-dom';
import { CompareBar } from '../components/CompareBar';
import { ErrorBanner } from '../components/ErrorBanner';
import { ListingCard } from '../components/ListingCard';
import { Spinner } from '../components/Spinner';
import { useApi } from '../hooks/useApi';
import { api } from '../services/api';
import type { ListingSummary } from '../types/api';
import { useCompare } from '../utils/compareStore';

export function SavedPage() {
  const saved = useApi(() => api.get<ListingSummary[]>('/api/saved'));
  const compare = useCompare();

  async function unsave(id: string) {
    await api.delete(`/api/saved/${id}`).catch(() => undefined);
    saved.reload();
  }

  return (
    <>
      <h1>Saved listings</h1>
      <ErrorBanner message={saved.error} />
      {saved.loading && !saved.data && <Spinner />}
      {saved.data && saved.data.length === 0 && (
        <p className="muted">
          Nothing saved yet. Tap ♡ Save on any listing. <Link to="/student">Browse listings</Link>
        </p>
      )}
      <div className="card-grid">
        {saved.data?.map((listing) => (
          <ListingCard
            key={listing.id}
            listing={listing}
            saved
            onToggleSave={() => unsave(listing.id)}
            compared={compare.isSelected(listing.id)}
            onToggleCompare={() => compare.toggle(listing.id)}
          />
        ))}
      </div>
      <CompareBar />
    </>
  );
}
