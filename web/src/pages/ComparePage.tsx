import type { ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { ErrorBanner } from '../components/ErrorBanner';
import { Spinner } from '../components/Spinner';
import { Stars } from '../components/StarRating';
import { useApi } from '../hooks/useApi';
import { api } from '../services/api';
import type { ListingDetail } from '../types/api';
import { useCompare } from '../utils/compareStore';
import { formatDistance, formatPeso, roomTypeLabel } from '../utils/format';

/** Up to 3 listings side by side (proposal: "compare up to three side by side"). */
export function ComparePage() {
  const compare = useCompare();
  const key = compare.ids.join(',');
  const result = useApi(
    () => (compare.ids.length === 0 ? Promise.resolve([] as ListingDetail[]) : api.get<ListingDetail[]>('/api/compare', { ids: compare.ids })),
    [key],
  );

  if (compare.ids.length === 0) {
    return (
      <>
        <h1>Compare listings</h1>
        <p className="muted">
          Pick up to 3 listings with “+ Compare”. <Link to="/student">Browse listings</Link>
        </p>
      </>
    );
  }

  const listings = result.data ?? [];
  const campusNames = listings[0]?.campusDistances.map((d) => d.campusName) ?? [];
  const row = (label: string, render: (h: ListingDetail) => ReactNode) => (
    <tr key={label}>
      <th scope="row">{label}</th>
      {listings.map((h) => (
        <td key={h.id}>{render(h)}</td>
      ))}
    </tr>
  );

  return (
    <>
      <div className="page-head">
        <h1>Compare listings</h1>
        <button type="button" className="btn btn-secondary" onClick={compare.clear}>
          Clear all
        </button>
      </div>
      {result.error && (
        <ErrorBanner message={`${result.error} One of the listings may no longer be available. Clear the selection and pick again.`} />
      )}
      {result.loading && !result.data && <Spinner />}
      {listings.length > 0 && (
        <div className="table-scroll">
          <table className="table compare-table">
            <thead>
              <tr>
                <th />
                {listings.map((h) => (
                  <th key={h.id} scope="col">
                    {h.photos[0] && <img src={h.photos[0]} alt="" className="compare-photo" />}
                    <Link to={`/student/listings/${h.id}`}>{h.name}</Link>
                    <br />
                    <button type="button" className="link-button" onClick={() => compare.remove(h.id)}>
                      Remove
                    </button>
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {row('Lowest price', (h) => (h.minPrice != null ? `${formatPeso(h.minPrice)}/month` : '-'))}
              {row('Free slots', (h) => h.totalAvailableSlots)}
              {row('Rating', (h) => (h.reviewCount > 0 ? <><Stars value={h.avgRating} /> {h.avgRating.toFixed(1)}</> : 'No reviews'))}
              {campusNames.map((name, i) =>
                row(`To ${name}`, (h) => {
                  const d = h.campusDistances.find((x) => x.campusName === name) ?? h.campusDistances[i];
                  return d ? `${formatDistance(d.distanceMeters)} · ${d.travelTimeMinutes} min` : '-';
                }),
              )}
              {row('Room types', (h) => [...new Set(h.rooms.map((r) => roomTypeLabel(r.roomType)))].join(', '))}
              {row('Amenities', (h) => h.amenities.map((a) => a.name).join(', '))}
              {row('Address', (h) => h.addressLine)}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}
