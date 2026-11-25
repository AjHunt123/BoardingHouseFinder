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

describe('time helpers', () => {
  it('says how long ago something happened', async () => {
    const { timeAgo } = await import('./format');
    const now = Date.parse('2026-11-25T10:00:00Z');
    expect(timeAgo('2026-11-25T09:59:40Z', now)).toBe('just now');
    expect(timeAgo('2026-11-25T09:55:00Z', now)).toBe('5 min ago');
    expect(timeAgo('2026-11-25T07:00:00Z', now)).toBe('3 h ago');
    expect(timeAgo(undefined, now)).toBe('never');
  });
});
