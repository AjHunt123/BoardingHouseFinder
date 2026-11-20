import { beforeEach, describe, expect, it } from 'vitest';
import { compareStore } from './compareStore';

describe('compare selection', () => {
  beforeEach(() => compareStore.clear());

  it('adds and removes a listing', () => {
    expect(compareStore.toggle('a')).toBe('added');
    expect(compareStore.getSnapshot()).toEqual(['a']);
    expect(compareStore.toggle('a')).toBe('removed');
    expect(compareStore.getSnapshot()).toEqual([]);
  });

  it('refuses a fourth listing', () => {
    compareStore.toggle('a');
    compareStore.toggle('b');
    compareStore.toggle('c');
    expect(compareStore.toggle('d')).toBe('full');
    expect(compareStore.getSnapshot()).toEqual(['a', 'b', 'c']);
  });

  it('remembers the selection in the browser', () => {
    compareStore.toggle('a');
    expect(JSON.parse(localStorage.getItem('bhf-compare') ?? '[]')).toEqual(['a']);
  });
});
