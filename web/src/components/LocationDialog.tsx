import { useEffect } from 'react';
import type { ListingSummary } from '../types/api';
import { formatDistance } from '../utils/format';
import { ListingsMap } from './ListingsMap';

/** Default nearby-alert radius used by the Android app (the listing page shows the stored value). */
const DEFAULT_RADIUS_M = 300;

interface Props {
  listing: Pick<
    ListingSummary,
    'id' | 'name' | 'addressLine' | 'city' | 'latitude' | 'longitude' | 'minPrice' | 'totalAvailableSlots' | 'distanceToCampusM' | 'travelTimeMinutes'
  >;
  radiusM?: number;
  onClose: () => void;
}

/** A pop-up map that shows exactly where one boarding house is, with its nearby-alert circle. */
export function LocationDialog({ listing, radiusM = DEFAULT_RADIUS_M, onClose }: Props) {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => e.key === 'Escape' && onClose();
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  const osmLink = `https://www.openstreetmap.org/?mlat=${listing.latitude}&mlon=${listing.longitude}#map=18/${listing.latitude}/${listing.longitude}`;
  const point = {
    id: listing.id,
    name: listing.name,
    latitude: listing.latitude,
    longitude: listing.longitude,
    minPrice: listing.minPrice,
    totalAvailableSlots: listing.totalAvailableSlots,
  };

  return (
    <div className="modal-backdrop" role="presentation" onClick={onClose}>
      <div
        className="modal card"
        role="dialog"
        aria-modal="true"
        aria-label={`Location of ${listing.name}`}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="modal-head">
          <div>
            <h3>{listing.name}</h3>
            <p className="muted">
              {listing.addressLine}
              {listing.city && !listing.addressLine.includes(listing.city) ? `, ${listing.city}` : ''}
            </p>
          </div>
          <button type="button" className="btn btn-secondary btn-small" onClick={onClose}>
            Close
          </button>
        </div>
        <ListingsMap points={[point]} height={360} single geofenceRadiusM={radiusM} />
        <p className="muted small">
          {listing.latitude.toFixed(5)}, {listing.longitude.toFixed(5)}
          {listing.distanceToCampusM !== undefined && listing.distanceToCampusM !== null
            ? ` · ${formatDistance(listing.distanceToCampusM)} from your campus`
            : ''}
          {' · '}
          <a href={osmLink} target="_blank" rel="noreferrer">
            Open in OpenStreetMap
          </a>
        </p>
      </div>
    </div>
  );
}
