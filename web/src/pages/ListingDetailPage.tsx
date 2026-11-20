import { useState, type FormEvent } from 'react';
import { Link, useParams } from 'react-router-dom';
import { CompareBar } from '../components/CompareBar';
import { ErrorBanner } from '../components/ErrorBanner';
import { InfoBanner } from '../components/InfoBanner';
import { ListingsMap } from '../components/ListingsMap';
import { ReportDialog } from '../components/ReportDialog';
import { Spinner } from '../components/Spinner';
import { Stars } from '../components/StarRating';
import { useApi } from '../hooks/useApi';
import { useReferenceData } from '../hooks/useReferenceData';
import { useSaved } from '../hooks/useSaved';
import { ApiError, api } from '../services/api';
import type { ListingDetail, ReservationRequestBody, Review } from '../types/api';
import { useCompare } from '../utils/compareStore';
import { formatDate, formatDistance, formatPeso, roomTypeLabel, todayIso } from '../utils/format';

export function ListingDetailPage() {
  const { id = '' } = useParams();
  const listing = useApi(() => api.get<ListingDetail>(`/api/listings/${id}`), [id]);
  const reviews = useApi(() => api.get<Review[]>(`/api/listings/${id}/reviews`), [id]);
  const { campuses } = useReferenceData();
  const saved = useSaved();
  const compare = useCompare();
  const [photo, setPhoto] = useState(0);
  const [reportTarget, setReportTarget] = useState<{ type: 'LISTING' | 'REVIEW'; id: string } | null>(null);
  const [reportSent, setReportSent] = useState(false);

  if (listing.loading && !listing.data) return <Spinner />;
  if (listing.error || !listing.data) {
    return (
      <>
        <ErrorBanner message={listing.error === 'Listing not found.' ? 'This listing is not available.' : listing.error} />
        <Link to="/student">Back to all listings</Link>
      </>
    );
  }
  const h = listing.data;
  const photos = h.photos.length > 0 ? h.photos : [];

  return (
    <>
      <p>
        <Link to="/student">← All listings</Link>
      </p>
      <div className="page-head">
        <div>
          <h1>{h.name}</h1>
          <p className="muted">{h.addressLine}</p>
        </div>
        <div className="row-buttons">
          <button type="button" className="btn btn-secondary" aria-pressed={saved.isSaved(h.id)} onClick={() => saved.toggle(h.id)}>
            {saved.isSaved(h.id) ? '♥ Saved' : '♡ Save'}
          </button>
          <button
            type="button"
            className="btn btn-secondary"
            aria-pressed={compare.isSelected(h.id)}
            disabled={!compare.isSelected(h.id) && compare.isFull}
            onClick={() => compare.toggle(h.id)}
          >
            {compare.isSelected(h.id) ? '✓ Comparing' : '+ Compare'}
          </button>
        </div>
      </div>
      <ErrorBanner message={saved.error} />

      <div className="detail-grid">
        <section>
          {photos.length > 0 ? (
            <div className="gallery">
              <img src={photos[photo]} alt={`${h.name}, photo ${photo + 1} of ${photos.length}`} />
              <div className="thumbs">
                {photos.map((url, i) => (
                  <button key={url} type="button" aria-label={`Show photo ${i + 1}`} aria-pressed={i === photo} onClick={() => setPhoto(i)}>
                    <img src={url} alt="" loading="lazy" />
                  </button>
                ))}
              </div>
            </div>
          ) : (
            <div className="listing-photo-missing">No photos</div>
          )}

          {h.description && <p>{h.description}</p>}

          <h2>Amenities</h2>
          <ul className="chips">
            {h.amenities.map((a) => (
              <li key={a.id} className="badge">
                {a.name}
              </li>
            ))}
          </ul>

          {h.houseRules && (
            <>
              <h2>House rules</h2>
              <p className="pre-line">{h.houseRules}</p>
            </>
          )}

          <h2>Location</h2>
          <ListingsMap points={[h]} campuses={campuses} height={300} single geofenceRadiusM={h.geofenceRadiusM} />
          <table className="table">
            <tbody>
              {h.campusDistances.map((d) => (
                <tr key={d.campusId}>
                  <td>{d.campusName}</td>
                  <td className="num">{formatDistance(d.distanceMeters)}</td>
                  <td className="num">about {d.travelTimeMinutes} min</td>
                </tr>
              ))}
            </tbody>
          </table>
          <p className="muted small">Distance is a straight-line estimate; travel time assumes city traffic.</p>
        </section>

        <aside>
          <div className="card">
            <h2>Rooms</h2>
            <p>
              {h.reviewCount > 0 ? (
                <>
                  <Stars value={h.avgRating} /> {h.avgRating.toFixed(1)} from {h.reviewCount} review(s)
                </>
              ) : (
                <span className="muted">No reviews yet</span>
              )}
            </p>
            <table className="table">
              <thead>
                <tr>
                  <th>Room</th>
                  <th className="num">Price</th>
                  <th className="num">Free</th>
                </tr>
              </thead>
              <tbody>
                {h.rooms.map((r) => (
                  <tr key={r.id}>
                    <td>
                      {r.label}
                      <br />
                      <small className="muted">{roomTypeLabel(r.roomType)}</small>
                    </td>
                    <td className="num">{formatPeso(r.monthlyPrice)}</td>
                    <td className="num">
                      {r.availableSlots} / {r.totalSlots}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <ReserveForm listing={h} onDone={listing.reload} />
        </aside>
      </div>

      <h2>Reviews</h2>
      <ErrorBanner message={reviews.error} />
      {reviews.data && reviews.data.length === 0 && <p className="muted">No reviews yet.</p>}
      <ul className="review-list">
        {reviews.data?.map((r) => (
          <li key={r.id} className="card">
            <div className="page-head">
              <strong>{r.authorName}</strong>
              <span>
                <Stars value={r.rating} /> <small className="muted">{formatDate(r.createdAt)}</small>
              </span>
            </div>
            {r.reviewText && <p>{r.reviewText}</p>}
            <button type="button" className="link-button" onClick={() => setReportTarget({ type: 'REVIEW', id: r.id })}>
              Report this review
            </button>
          </li>
        ))}
      </ul>

      <p>
        <button type="button" className="link-button" onClick={() => setReportTarget({ type: 'LISTING', id: h.id })}>
          Report this listing
        </button>
      </p>
      {reportSent && <InfoBanner tone="success">Thank you. An administrator will look at your report.</InfoBanner>}
      {reportTarget && (
        <ReportDialog
          targetType={reportTarget.type}
          targetId={reportTarget.id}
          onClose={() => setReportTarget(null)}
          onSent={() => {
            setReportTarget(null);
            setReportSent(true);
          }}
        />
      )}
      <CompareBar />
    </>
  );
}

/** Reservation request for one room. Business rules (free slot, one request per room) are checked by the server. */
function ReserveForm({ listing, onDone }: { listing: ListingDetail; onDone: () => void }) {
  const freeRooms = listing.rooms.filter((r) => r.availableSlots > 0);
  const [roomId, setRoomId] = useState(freeRooms[0]?.id ?? '');
  const [moveInDate, setMoveInDate] = useState('');
  const [message, setMessage] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [done, setDone] = useState(false);

  if (freeRooms.length === 0) {
    return <InfoBanner tone="warning">This boarding house is fully booked right now.</InfoBanner>;
  }
  if (done) {
    return (
      <InfoBanner tone="success">
        Request sent. The landlord will approve or decline it. <Link to="/student/reservations">See my reservations</Link>
      </InfoBanner>
    );
  }

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const body: ReservationRequestBody = {
        listingId: listing.id,
        roomId,
        moveInDate: moveInDate || undefined,
        message: message.trim() || undefined,
      };
      await api.post('/api/reservations', body);
      setDone(true);
      onDone();
    } catch (e) {
      setError(e instanceof ApiError || e instanceof Error ? e.message : 'Could not send the request.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="card form" onSubmit={submit} aria-label="Reserve a room">
      <h2>Reserve a slot</h2>
      <ErrorBanner message={error} />
      <label>
        Room
        <select value={roomId} onChange={(e) => setRoomId(e.target.value)} required>
          {freeRooms.map((r) => (
            <option key={r.id} value={r.id}>
              {r.label}: {formatPeso(r.monthlyPrice)}/month ({r.availableSlots} free)
            </option>
          ))}
        </select>
      </label>
      <label>
        Move-in date (optional)
        <input type="date" min={todayIso()} value={moveInDate} onChange={(e) => setMoveInDate(e.target.value)} />
      </label>
      <label>
        Message to the landlord (optional)
        <textarea rows={3} maxLength={500} value={message} onChange={(e) => setMessage(e.target.value)} />
      </label>
      <button type="submit" className="btn" disabled={busy || !roomId}>
        {busy ? 'Sending...' : 'Send reservation request'}
      </button>
      <small className="muted">No payment is taken. The landlord approves or declines your request.</small>
    </form>
  );
}
