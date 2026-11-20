import { useState, type FormEvent } from 'react';
import { api } from '../services/api';
import type { ListingDetail, Room, RoomBody, RoomType } from '../types/api';
import { formatPeso, roomTypeLabel } from '../utils/format';
import { ErrorBanner } from './ErrorBanner';

const TYPES: RoomType[] = ['SINGLE', 'DOUBLE', 'SHARED', 'BEDSPACE', 'STUDIO'];

interface Props {
  listingId: string;
  rooms: Room[];
  disabled?: boolean;
  /** Called with the updated listing after every change. */
  onChanged: (listing: ListingDetail) => void;
}

interface Draft {
  roomType: RoomType;
  label: string;
  monthlyPrice: string;
  totalSlots: string;
  availableSlots: string;
}

const EMPTY: Draft = { roomType: 'SINGLE', label: '', monthlyPrice: '', totalSlots: '1', availableSlots: '' };

function toBody(d: Draft): RoomBody | string {
  const price = Number(d.monthlyPrice);
  const total = Number(d.totalSlots);
  if (!d.label.trim()) return 'Give the room a name, for example “Single room with fan”.';
  if (!Number.isFinite(price) || price <= 0) return 'Enter the monthly price in pesos (more than 0).';
  if (!Number.isInteger(total) || total < 1 || total > 200) return 'Total slots must be a whole number from 1 to 200.';
  const body: RoomBody = { roomType: d.roomType, label: d.label.trim(), monthlyPrice: price, totalSlots: total };
  if (d.availableSlots.trim() !== '') {
    const free = Number(d.availableSlots);
    if (!Number.isInteger(free) || free < 0 || free > total) return 'Free slots must be a whole number from 0 up to the total.';
    body.availableSlots = free;
  }
  return body;
}

function RoomForm({ initial, submitLabel, onSubmit, onCancel }: { initial: Draft; submitLabel: string; onSubmit: (b: RoomBody) => Promise<void>; onCancel?: () => void }) {
  const [draft, setDraft] = useState<Draft>(initial);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const set = (patch: Partial<Draft>) => setDraft((d) => ({ ...d, ...patch }));

  async function submit(event: FormEvent) {
    event.preventDefault();
    const body = toBody(draft);
    if (typeof body === 'string') return setError(body);
    setBusy(true);
    setError(null);
    try {
      await onSubmit(body);
      setDraft(EMPTY);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not save the room.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="room-form" onSubmit={submit} aria-label={submitLabel}>
      <ErrorBanner message={error} />
      <div className="room-grid">
        <label>
          Type
          <select value={draft.roomType} onChange={(e) => set({ roomType: e.target.value as RoomType })}>
            {TYPES.map((t) => (
              <option key={t} value={t}>
                {roomTypeLabel(t)}
              </option>
            ))}
          </select>
        </label>
        <label>
          Name
          <input value={draft.label} onChange={(e) => set({ label: e.target.value })} maxLength={100} placeholder="Single room with fan" />
        </label>
        <label>
          Price per month (₱)
          <input type="number" min={1} step="any" value={draft.monthlyPrice} onChange={(e) => set({ monthlyPrice: e.target.value })} />
        </label>
        <label>
          Total slots
          <input type="number" min={1} max={200} value={draft.totalSlots} onChange={(e) => set({ totalSlots: e.target.value })} />
        </label>
        <label>
          Free slots
          <input type="number" min={0} max={200} value={draft.availableSlots} onChange={(e) => set({ availableSlots: e.target.value })} placeholder="same as total" />
        </label>
      </div>
      <div className="row-buttons">
        <button type="submit" className="btn btn-small" disabled={busy}>
          {busy ? 'Saving...' : submitLabel}
        </button>
        {onCancel && (
          <button type="button" className="btn btn-secondary btn-small" onClick={onCancel}>
            Cancel
          </button>
        )}
      </div>
    </form>
  );
}

/** Add, change and remove the room types of one listing. Every change goes straight to the server. */
export function RoomsEditor({ listingId, rooms, disabled, onChanged }: Props) {
  const [editing, setEditing] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const base = `/api/landlord/listings/${listingId}/rooms`;

  async function remove(room: Room) {
    if (!window.confirm(`Remove ${room.label}?`)) return;
    setError(null);
    try {
      onChanged(await api.delete<ListingDetail>(`${base}/${room.id}`));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not remove the room.');
    }
  }

  return (
    <section className="card" aria-label="Rooms">
      <h2>Rooms</h2>
      <p className="muted small">Add each kind of room you rent out. Students reserve one slot of a room type at a time.</p>
      <ErrorBanner message={error} />
      {rooms.length === 0 && <p className="muted">No rooms yet. Add at least one before you submit.</p>}
      <ul className="room-list">
        {rooms.map((r) => (
          <li key={r.id}>
            {editing === r.id ? (
              <RoomForm
                initial={{ roomType: r.roomType, label: r.label, monthlyPrice: String(r.monthlyPrice), totalSlots: String(r.totalSlots), availableSlots: String(r.availableSlots) }}
                submitLabel="Save room"
                onCancel={() => setEditing(null)}
                onSubmit={async (b) => {
                  onChanged(await api.put<ListingDetail>(`${base}/${r.id}`, b));
                  setEditing(null);
                }}
              />
            ) : (
              <div className="page-head">
                <div>
                  <strong>{r.label}</strong>
                  <p className="muted small">
                    {roomTypeLabel(r.roomType)} · {formatPeso(r.monthlyPrice)}/month · {r.availableSlots} of {r.totalSlots} free
                  </p>
                </div>
                {!disabled && (
                  <div className="row-buttons">
                    <button type="button" className="btn btn-secondary btn-small" onClick={() => setEditing(r.id)}>
                      Edit
                    </button>
                    <button type="button" className="btn btn-secondary btn-small" onClick={() => remove(r)}>
                      Remove
                    </button>
                  </div>
                )}
              </div>
            )}
          </li>
        ))}
      </ul>
      {!disabled && (
        <>
          <h3>Add a room type</h3>
          <RoomForm initial={EMPTY} submitLabel="Add room" onSubmit={async (b) => onChanged(await api.post<ListingDetail>(base, b))} />
        </>
      )}
    </section>
  );
}
