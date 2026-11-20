import { describe, expect, it } from 'vitest';
import { amenityLabel, formatDate, formatDistance, formatPeso } from './format';

describe('format helpers', () => {
  it('formats pesos', () => {
    expect(formatPeso(3500)).toBe('₱3,500');
    expect(formatPeso(undefined)).toBe('-');
  });
  it('formats distances', () => {
    expect(formatDistance(149.4)).toBe('149 m');
    expect(formatDistance(1240)).toBe('1.2 km');
    expect(formatDistance(undefined)).toBe('');
  });
  it('formats dates and survives bad input', () => {
    expect(formatDate('2026-11-17T12:00:00Z')).toBe('Nov 17, 2026');
    expect(formatDate('not a date')).toBe('');
    expect(formatDate(undefined)).toBe('');
  });
  it('turns amenity ids into labels', () => {
    expect(amenityLabel('air-conditioning')).toBe('Air conditioning');
    expect(amenityLabel('wifi')).toBe('Wifi');
  });
});
