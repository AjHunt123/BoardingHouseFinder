import { useEffect, useState, type FormEvent } from 'react';
import type { Amenity, Campus } from '../types/api';
import { roomTypeLabel } from '../utils/format';
import { DEFAULT_FILTERS, ROOM_TYPE_OPTIONS, SORT_OPTIONS, type ListingFilters } from '../utils/filters';

interface Props {
  filters: ListingFilters;
  amenities: Amenity[];
  campuses: Campus[];
  defaultCampusId?: string;
  onApply: (filters: ListingFilters) => void;
}

const DISTANCE_OPTIONS = [
  { value: '', label: 'Any distance' },
  { value: '300', label: 'Within 300 m' },
  { value: '500', label: 'Within 500 m' },
  { value: '1000', label: 'Within 1 km' },
  { value: '2000', label: 'Within 2 km' },
  { value: '5000', label: 'Within 5 km' },
];

/** The search form. Nothing is searched until the student clicks Search (or Reset). */
export function FiltersPanel({ filters, amenities, campuses, defaultCampusId, onApply }: Props) {
  const [draft, setDraft] = useState<ListingFilters>(filters);
  // Open on wide screens; folded on phones so the results are visible first.
  const [open, setOpen] = useState(() => typeof window === 'undefined' || window.innerWidth > 600);
  useEffect(() => setDraft(filters), [filters]);

  const set = <K extends keyof ListingFilters>(key: K, value: ListingFilters[K]) => setDraft((d) => ({ ...d, [key]: value }));
  const toggleAmenity = (id: string) =>
    set('amenityIds', draft.amenityIds.includes(id) ? draft.amenityIds.filter((a) => a !== id) : [...draft.amenityIds, id]);

  function submit(event: FormEvent) {
    event.preventDefault();
    onApply({ ...draft, page: 0 });
  }

  return (
    <details className="filters-box card" open={open} onToggle={(e) => setOpen((e.currentTarget as HTMLDetailsElement).open)}>
      <summary>Search and filters</summary>
      <form className="filters" onSubmit={submit} aria-label="Search filters">
      <label className="filters-wide">
        Search
        <input value={draft.q} onChange={(e) => set('q', e.target.value)} placeholder="Name, street or city" />
      </label>
      <label>
        Min price (₱)
        <input type="number" min={0} step={100} value={draft.minPrice} onChange={(e) => set('minPrice', e.target.value)} />
      </label>
      <label>
        Max price (₱)
        <input type="number" min={0} step={100} value={draft.maxPrice} onChange={(e) => set('maxPrice', e.target.value)} />
      </label>
      <label>
        Room type
        <select value={draft.roomType} onChange={(e) => set('roomType', e.target.value)}>
          <option value="">Any</option>
          {ROOM_TYPE_OPTIONS.map((t) => (
            <option key={t} value={t}>
              {roomTypeLabel(t)}
            </option>
          ))}
        </select>
      </label>
      <label>
        Campus
        <select value={draft.campusId || defaultCampusId || ''} onChange={(e) => set('campusId', e.target.value)}>
          {campuses.map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}
            </option>
          ))}
        </select>
      </label>
      <label>
        Distance to campus
        <select value={draft.maxDistanceM} onChange={(e) => set('maxDistanceM', e.target.value)}>
          {DISTANCE_OPTIONS.map((o) => (
            <option key={o.value} value={o.value}>
              {o.label}
            </option>
          ))}
        </select>
      </label>
      <label>
        Rating
        <select value={draft.minRating} onChange={(e) => set('minRating', e.target.value)}>
          <option value="">Any rating</option>
          <option value="3">3 stars and up</option>
          <option value="4">4 stars and up</option>
          <option value="4.5">4.5 stars and up</option>
        </select>
      </label>
      <label>
        Sort by
        <select value={draft.sort} onChange={(e) => set('sort', e.target.value)}>
          {SORT_OPTIONS.map((o) => (
            <option key={o.value} value={o.value}>
              {o.label}
            </option>
          ))}
        </select>
      </label>
      <fieldset className="filters-wide amenity-checks">
        <legend>Must have</legend>
        {amenities.map((a) => (
          <label key={a.id} className="check">
            <input type="checkbox" checked={draft.amenityIds.includes(a.id)} onChange={() => toggleAmenity(a.id)} />
            {a.name}
          </label>
        ))}
      </fieldset>
      <div className="filters-wide row-buttons">
        <button type="submit" className="btn">
          Search
        </button>
        <button type="button" className="btn btn-secondary" onClick={() => onApply({ ...DEFAULT_FILTERS, view: filters.view })}>
          Reset
        </button>
      </div>
      </form>
    </details>
  );
}
