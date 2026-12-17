import { useEffect, useState, type FormEvent } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ErrorBanner } from '../../components/ErrorBanner';
import { InfoBanner } from '../../components/InfoBanner';
import { LocationPicker } from '../../components/LocationPicker';
import { PhotoManager } from '../../components/PhotoManager';
import { RoomsEditor } from '../../components/RoomsEditor';
import { Spinner } from '../../components/Spinner';
import { StatusBadge } from '../../components/StatusBadge';
import { useApi } from '../../hooks/useApi';
import { useAuth } from '../../hooks/useAuth';
import { useReferenceData } from '../../hooks/useReferenceData';
import { ApiError, api } from '../../services/api';
import type { ListingDetail, ListingFormBody } from '../../types/api';
import { submitBlocker } from './MyListingsPage';

interface FormState {
  name: string;
  description: string;
  addressLine: string;
  city: string;
  latitude: string;
  longitude: string;
  houseRules: string;
  geofenceRadiusM: string;
  amenityIds: string[];
  photoUrls: string[];
}

const EMPTY: FormState = {
  name: '',
  description: '',
  addressLine: '',
  city: 'Cebu City',
  latitude: '',
  longitude: '',
  houseRules: '',
  geofenceRadiusM: '300',
  amenityIds: [],
  photoUrls: [],
};

function fromListing(l: ListingDetail): FormState {
  const photos = [...l.photos];
  return {
    name: l.name,
    description: l.description ?? '',
    addressLine: l.addressLine,
    city: l.city,
    latitude: String(l.latitude),
    longitude: String(l.longitude),
    houseRules: l.houseRules ?? '',
    geofenceRadiusM: String(l.geofenceRadiusM),
    amenityIds: l.amenities.map((a) => a.id),
    photoUrls: photos,
  };
}

/** Checks the form like the server does and returns the body to send, or a message to show. */
export function buildBody(f: FormState): ListingFormBody | string {
  if (!f.name.trim()) return 'Enter the name of the boarding house.';
  if (!f.addressLine.trim()) return 'Enter the street address.';
  if (!f.city.trim()) return 'Enter the city.';
  const latitude = Number(f.latitude);
  const longitude = Number(f.longitude);
  if (f.latitude.trim() === '' || f.longitude.trim() === '' || !Number.isFinite(latitude) || !Number.isFinite(longitude))
    return 'Set the location: click the map or type the latitude and longitude.';
  if (latitude < -90 || latitude > 90) return 'Latitude must be between -90 and 90.';
  if (longitude < -180 || longitude > 180) return 'Longitude must be between -180 and 180.';
  const radius = Number(f.geofenceRadiusM);
  if (!Number.isInteger(radius) || radius < 50 || radius > 5000) return 'The nearby-alert radius must be a whole number from 50 to 5000 metres.';
  const photoUrls = f.photoUrls.map((u) => u.trim()).filter(Boolean);
  const bad = photoUrls.find((u) => !/^https:\/\/\S+$/.test(u));
  if (bad) return `Photo links must start with https:// (check “${bad.slice(0, 40)}”).`;
  return {
    name: f.name.trim(),
    description: f.description.trim() || undefined,
    addressLine: f.addressLine.trim(),
    city: f.city.trim(),
    latitude,
    longitude,
    houseRules: f.houseRules.trim() || undefined,
    amenityIds: f.amenityIds,
    photoUrls,
    geofenceRadiusM: radius,
  };
}

export function ListingFormPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const isNew = !id;
  const { amenities } = useReferenceData();
  const { user } = useAuth();
  const verified = user?.landlordVerificationStatus === 'VERIFIED';
  const loaded = useApi(() => (id ? api.get<ListingDetail>(`/api/landlord/listings/${id}`) : Promise.resolve(null)), [id]);
  const [listing, setListing] = useState<ListingDetail | null>(null);
  const [form, setForm] = useState<FormState>(EMPTY);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [saved, setSaved] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (loaded.data) {
      setListing(loaded.data);
      setForm(fromListing(loaded.data));
    }
  }, [loaded.data]);

  const set = (patch: Partial<FormState>) => setForm((f) => ({ ...f, ...patch }));
  const radius = Number(form.geofenceRadiusM) >= 50 ? Number(form.geofenceRadiusM) : 300;
  const lat = form.latitude.trim() === '' ? null : Number(form.latitude);
  const lng = form.longitude.trim() === '' ? null : Number(form.longitude);

  async function save(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setFieldErrors({});
    setSaved(null);
    const body = buildBody(form);
    if (typeof body === 'string') return setError(body);
    setBusy(true);
    try {
      if (isNew) {
        const created = await api.post<ListingDetail>('/api/landlord/listings', body);
        navigate(`/landlord/listings/${created.id}`, { replace: true, state: { justCreated: true } });
      } else {
        const updated = await api.put<ListingDetail>(`/api/landlord/listings/${id}`, body);
        setListing(updated);
        setForm(fromListing(updated));
        setSaved('Saved.');
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not save the listing.');
      if (e instanceof ApiError && e.fieldErrors) setFieldErrors(e.fieldErrors);
    } finally {
      setBusy(false);
    }
  }

  if (!isNew && !listing && !loaded.error) return <Spinner />;
  if (!isNew && loaded.error && !listing) {
    return (
      <>
        <ErrorBanner message={loaded.error} />
        <Link to="/landlord/listings">← My listings</Link>
      </>
    );
  }
  const canSubmit = listing?.status === 'DRAFT' || listing?.status === 'REJECTED';
  const unsaved = !!listing && JSON.stringify(form.photoUrls) !== JSON.stringify(listing.photos);
  const blocker = listing ? (unsaved ? 'Click “Save changes” first so your photos are counted.' : submitBlocker(listing, verified)) : null;

  async function submitForApproval() {
    if (!listing) return;
    setError(null);
    setSaved(null);
    setBusy(true);
    try {
      const updated = await api.postNoBody<ListingDetail>(`/api/landlord/listings/${listing.id}/submit`);
      if (updated && typeof updated === 'object' && 'status' in updated) setListing(updated);
      else navigate('/landlord/listings');
      setSaved('Sent for approval. An administrator will check it.');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not send the listing for approval.');
    } finally {
      setBusy(false);
    }
  }
  const locked = listing?.status === 'ARCHIVED' || listing?.status === 'SUSPENDED';

  return (
    <>
      <p>
        <Link to="/landlord/listings">← My listings</Link>
      </p>
      <div className="page-head">
        <h1>{isNew ? 'New listing' : 'Edit listing'}</h1>
        {listing && <StatusBadge status={listing.status} />}
      </div>
      {isNew && <InfoBanner>Fill in the details first. After you save, you can add your rooms.</InfoBanner>}
      {listing?.status === 'REJECTED' && listing.rejectionReason && <InfoBanner tone="warning">Not approved: {listing.rejectionReason}</InfoBanner>}
      {listing?.status === 'APPROVED' && <InfoBanner>This listing is live. Changes show to students as soon as you save.</InfoBanner>}
      {locked && <InfoBanner tone="warning">This listing is {listing?.status.toLowerCase()}, so it cannot be edited.</InfoBanner>}

      <form className="card form" onSubmit={save} aria-label="Listing details">
        <ErrorBanner message={error} />
        {Object.keys(fieldErrors).length > 0 && (
          <ul className="field-error">
            {Object.entries(fieldErrors).map(([field, message]) => (
              <li key={field}>
                {field}: {message}
              </li>
            ))}
          </ul>
        )}
        {saved && <InfoBanner tone="success">{saved}</InfoBanner>}
        <fieldset disabled={locked} className="plain-fieldset">
          <label>
            Name
            <input value={form.name} onChange={(e) => set({ name: e.target.value })} maxLength={150} />
          </label>
          <label>
            Description
            <textarea value={form.description} onChange={(e) => set({ description: e.target.value })} maxLength={2000} rows={4} />
          </label>
          <label>
            Street address
            <input value={form.addressLine} onChange={(e) => set({ addressLine: e.target.value })} maxLength={255} />
          </label>
          <label>
            City
            <input value={form.city} onChange={(e) => set({ city: e.target.value })} maxLength={100} />
          </label>

          <h2>Location</h2>
          <LocationPicker latitude={lat} longitude={lng} radiusM={radius} onPick={(a, b) => set({ latitude: String(a), longitude: String(b) })} />
          <div className="room-grid">
            <label>
              Latitude
              <input value={form.latitude} onChange={(e) => set({ latitude: e.target.value })} inputMode="decimal" />
            </label>
            <label>
              Longitude
              <input value={form.longitude} onChange={(e) => set({ longitude: e.target.value })} inputMode="decimal" />
            </label>
            <label>
              Nearby-alert radius (metres)
              <input type="number" min={50} max={5000} value={form.geofenceRadiusM} onChange={(e) => set({ geofenceRadiusM: e.target.value })} />
            </label>
          </div>

          <h2>Photos</h2>
          <PhotoManager urls={form.photoUrls} onChange={(photoUrls) => set({ photoUrls })} disabled={locked} />
          {form.photoUrls.length < 3 && (
            <p className="small field-error">
              You have {form.photoUrls.length} photo(s). At least 3 are needed before you can submit for approval.
            </p>
          )}

          <h2>Amenities</h2>
          <div className="amenity-grid">
            {amenities.map((a) => (
              <label key={a.id} className="check">
                <input
                  type="checkbox"
                  checked={form.amenityIds.includes(a.id)}
                  onChange={(e) => set({ amenityIds: e.target.checked ? [...form.amenityIds, a.id] : form.amenityIds.filter((x) => x !== a.id) })}
                />
                {a.name}
              </label>
            ))}
          </div>

          <label>
            House rules
            <textarea value={form.houseRules} onChange={(e) => set({ houseRules: e.target.value })} maxLength={2000} rows={3} />
          </label>
        </fieldset>
        {!locked && (
          <div className="row-buttons">
            <button type="submit" className="btn" disabled={busy}>
              {busy ? 'Saving...' : isNew ? 'Save and add rooms' : 'Save changes'}
            </button>
          </div>
        )}
      </form>

      {listing && (
        <RoomsEditor
          listingId={listing.id}
          rooms={listing.rooms}
          disabled={locked}
          onChanged={(updated) => {
            setListing(updated);
            setSaved(null);
          }}
        />
      )}

      {listing && canSubmit && (
        <div className="card">
          <h2>Send for approval</h2>
          <p className="small muted">A listing needs a verified account, at least 3 photos and at least one room type before an administrator can check it.</p>
          {blocker ? <InfoBanner tone="warning">To submit: {blocker}</InfoBanner> : <InfoBanner tone="success">Everything is ready. You can send this listing for approval.</InfoBanner>}
          <div className="row-buttons">
            <button type="button" className="btn" disabled={blocker !== null || busy} onClick={submitForApproval}>
              Submit for approval
            </button>
          </div>
        </div>
      )}
    </>
  );
}