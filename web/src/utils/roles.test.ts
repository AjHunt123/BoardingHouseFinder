import { describe, expect, it } from 'vitest';
import { homePathFor, navFor, roleLabel } from './roles';

describe('role helpers', () => {
  it('sends each role to its own home page', () => {
    expect(homePathFor('STUDENT')).toBe('/student');
    expect(homePathFor('LANDLORD')).toBe('/landlord');
    expect(homePathFor('ADMIN')).toBe('/admin');
  });
  it('starts every menu with the role home and includes notifications', () => {
    (['STUDENT', 'LANDLORD', 'ADMIN'] as const).forEach((role) => {
      const items = navFor(role);
      expect(items[0].to).toBe(homePathFor(role));
      expect(items.map((i) => i.to)).toContain('/notifications');
    });
  });
  it('writes readable role names', () => {
    expect(roleLabel('LANDLORD')).toBe('Landlord');
  });
});
