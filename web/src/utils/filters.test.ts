import { describe, expect, it } from 'vitest';
import { DEFAULT_FILTERS, MAP_PAGE_SIZE, PAGE_SIZE, filtersToParams, filtersToQuery, parseFilters } from './filters';

describe('search filters in the page address', () => {
  it('an empty address gives the defaults', () => {
    expect(parseFilters(new URLSearchParams())).toEqual(DEFAULT_FILTERS);
  });

  it('round-trips every filter through the address', () => {
    const filters = { ...DEFAULT_FILTERS, q: 'sunrise', maxPrice: '4000', roomType: 'SINGLE', amenityIds: ['wifi', 'laundry'], campusId: 'uc-main', maxDistanceM: '500', minRating: '4', sort: 'PRICE_ASC', page: 2, view: 'map' as const };
    expect(parseFilters(filtersToParams(filters))).toEqual(filters);
  });

  it('keeps the address short by leaving out defaults', () => {
    expect(filtersToParams(DEFAULT_FILTERS).toString()).toBe('');
  });

  it('ignores a broken page number', () => {
    expect(parseFilters(new URLSearchParams('page=abc')).page).toBe(0);
    expect(parseFilters(new URLSearchParams('page=-3')).page).toBe(0);
  });

  it('always sends a campus, using the default when none is chosen', () => {
    expect(filtersToQuery(DEFAULT_FILTERS, 'uc-banilad')?.campusId).toBe('uc-banilad');
    expect(filtersToQuery({ ...DEFAULT_FILTERS, campusId: 'uc-main' }, 'uc-banilad')?.campusId).toBe('uc-main');
  });

  it('the list asks for one page, the map asks for everything on page 0', () => {
    expect(filtersToQuery({ ...DEFAULT_FILTERS, page: 2 })).toMatchObject({ page: 2, size: PAGE_SIZE });
    expect(filtersToQuery({ ...DEFAULT_FILTERS, page: 2, view: 'map' })).toMatchObject({ page: 0, size: MAP_PAGE_SIZE });
  });
});
