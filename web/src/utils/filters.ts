import type { RequestOptions } from '../services/api';

export type ViewMode = 'list' | 'map';

/** Everything the search form can set. Kept in the page address so results can be shared and Back works. */
export interface ListingFilters {
  q: string;
  minPrice: string;
  maxPrice: string;
  roomType: string;
  amenityIds: string[];
  campusId: string;
  maxDistanceM: string;
  minRating: string;
  sort: string;
  page: number;
  view: ViewMode;
}

export const PAGE_SIZE = 9;
/** The map shows every match on one screen, so it asks for the largest page the API allows. */
export const MAP_PAGE_SIZE = 50;

export const DEFAULT_FILTERS: ListingFilters = {
  q: '',
  minPrice: '',
  maxPrice: '',
  roomType: '',
  amenityIds: [],
  campusId: '',
  maxDistanceM: '',
  minRating: '',
  sort: 'NEWEST',
  page: 0,
  view: 'list',
};

export const SORT_OPTIONS: Array<{ value: string; label: string }> = [
  { value: 'NEWEST', label: 'Newest' },
  { value: 'PRICE_ASC', label: 'Price: low to high' },
  { value: 'PRICE_DESC', label: 'Price: high to low' },
  { value: 'DISTANCE', label: 'Nearest to campus' },
  { value: 'RATING', label: 'Best rated' },
];

export const ROOM_TYPE_OPTIONS = ['SINGLE', 'DOUBLE', 'SHARED', 'BEDSPACE', 'STUDIO'];

export function parseFilters(params: URLSearchParams): ListingFilters {
  const page = Number.parseInt(params.get('page') ?? '0', 10);
  return {
    q: params.get('q') ?? '',
    minPrice: params.get('minPrice') ?? '',
    maxPrice: params.get('maxPrice') ?? '',
    roomType: params.get('roomType') ?? '',
    amenityIds: (params.get('amenities') ?? '').split(',').filter(Boolean),
    campusId: params.get('campus') ?? '',
    maxDistanceM: params.get('maxDistance') ?? '',
    minRating: params.get('minRating') ?? '',
    sort: params.get('sort') ?? 'NEWEST',
    page: Number.isFinite(page) && page > 0 ? page : 0,
    view: params.get('view') === 'map' ? 'map' : 'list',
  };
}

/** Only values that differ from the defaults go into the address, to keep it short. */
export function filtersToParams(filters: ListingFilters): URLSearchParams {
  const params = new URLSearchParams();
  const put = (key: string, value: string) => {
    if (value.trim() !== '') params.set(key, value.trim());
  };
  put('q', filters.q);
  put('minPrice', filters.minPrice);
  put('maxPrice', filters.maxPrice);
  put('roomType', filters.roomType);
  if (filters.amenityIds.length > 0) params.set('amenities', filters.amenityIds.join(','));
  put('campus', filters.campusId);
  put('maxDistance', filters.maxDistanceM);
  put('minRating', filters.minRating);
  if (filters.sort !== DEFAULT_FILTERS.sort) params.set('sort', filters.sort);
  if (filters.page > 0) params.set('page', String(filters.page));
  if (filters.view === 'map') params.set('view', 'map');
  return params;
}

/**
 * The query sent to GET /api/listings. A campus is always included (the student's default campus when none
 * is chosen) so every card shows its distance and travel time, and distance sorting always has one.
 */
export function filtersToQuery(filters: ListingFilters, defaultCampusId?: string): RequestOptions['query'] {
  const onMap = filters.view === 'map';
  return {
    q: filters.q.trim(),
    minPrice: filters.minPrice,
    maxPrice: filters.maxPrice,
    roomType: filters.roomType,
    amenityIds: filters.amenityIds,
    campusId: filters.campusId || defaultCampusId || undefined,
    maxDistanceM: filters.maxDistanceM,
    minRating: filters.minRating,
    sort: filters.sort,
    page: onMap ? 0 : filters.page,
    size: onMap ? MAP_PAGE_SIZE : PAGE_SIZE,
  };
}
