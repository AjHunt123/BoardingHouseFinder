import { useState } from 'react';
import { Link } from 'react-router-dom';
import type { ListingSummary } from '../types/api';
import { formatDistance, formatPeso } from '../utils/format';
import { LocationDialog } from './LocationDialog';

interface Props {
  listing: ListingSummary;
  /** When given, the card shows Save and Compare buttons (student pages). */
  saved?: boolean;
  onToggleSave?: () => void;
  compared?: boolean;
  onToggleCompare?: () => void;
}

export function ListingCard({ listing, saved, onToggleSave, compared, onToggleCompare }: Props) {
  const full = listing.totalAvailableSlots === 0;
  const [showLocation, setShowLocation] = useState(false);
  const hasLocation = Number.isFinite(listing.latitude) && Number.isFinite(listing.longitude);
  return (
    <article className="listing-card">
      <Link to={`/student/listings/${listing.id}`} className="listing-link">
        {listing.coverPhoto ? (
          <img src={listing.coverPhoto} alt={`Photo of ${listing.name}`} loading="lazy" />
        ) : (
          <div className="listing-photo-missing">No photo</div>
        )}
        <div className="listing-body">
          <h3>{listing.name}</h3>
          <p className="muted">{listing.addressLine}</p>
          <p className="listing-price">
            {listing.minPrice !== undefined && listing.minPrice !== null ? (
              <>
                from <strong>{formatPeso(listing.minPrice)}</strong>/month
              </>
            ) : (
              'No rooms yet'
            )}
          </p>
          <p className="listing-meta">
            <span className={full ? 'badge badge-red' : 'badge badge-green'}>
              {full ? 'Fully booked' : `${listing.totalAvailableSlots} free`}
            </span>
            {listing.reviewCount > 0 && (
              <span className="badge">
                ★ {listing.avgRating.toFixed(1)} ({listing.reviewCount})
              </span>
            )}
            {listing.distanceToCampusM !== undefined && listing.distanceToCampusM !== null && (
              <span className="badge">
                {formatDistance(listing.distanceToCampusM)}
                {listing.travelTimeMinutes ? ` · ${listing.travelTimeMinutes} min` : ''}
              </span>
            )}
          </p>
        </div>
      </Link>
      <div className="listing-actions">
        {hasLocation && (
          <button type="button" className="btn btn-secondary btn-small" onClick={() => setShowLocation(true)}>
            📍 Show on map
          </button>
        )}
        {onToggleSave && (
          <button type="button" className="btn btn-secondary btn-small" aria-pressed={saved} onClick={onToggleSave}>
            {saved ? '♥ Saved' : '♡ Save'}
          </button>
        )}
        {onToggleCompare && (
          <button type="button" className="btn btn-secondary btn-small" aria-pressed={compared} onClick={onToggleCompare}>
            {compared ? '✓ Comparing' : '+ Compare'}
          </button>
        )}
      </div>
      {showLocation && <LocationDialog listing={listing} onClose={() => setShowLocation(false)} />}
    </article>
  );
}
