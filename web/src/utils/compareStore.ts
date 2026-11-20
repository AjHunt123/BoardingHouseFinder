import { useSyncExternalStore } from 'react';

/** The listings a student picked to compare (at most 3), remembered in this browser only. */
export const MAX_COMPARE = 3;
const STORAGE_KEY = 'bhf-compare';

function read(): string[] {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    const value: unknown = raw ? JSON.parse(raw) : [];
    return Array.isArray(value) ? value.filter((x): x is string => typeof x === 'string').slice(0, MAX_COMPARE) : [];
  } catch {
    return [];
  }
}

let snapshot: string[] = read();
const listeners = new Set<() => void>();

function write(ids: string[]): void {
  snapshot = ids;
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(ids));
  } catch {
    // storage may be blocked; the selection then lasts until the page is reloaded
  }
  listeners.forEach((listener) => listener());
}

export const compareStore = {
  subscribe(listener: () => void): () => void {
    listeners.add(listener);
    return () => {
      listeners.delete(listener);
    };
  },
  getSnapshot: (): string[] => snapshot,
  /** Adds or removes. Returns 'full' (and changes nothing) when 3 are already selected. */
  toggle(id: string): 'added' | 'removed' | 'full' {
    if (snapshot.includes(id)) {
      write(snapshot.filter((x) => x !== id));
      return 'removed';
    }
    if (snapshot.length >= MAX_COMPARE) return 'full';
    write([...snapshot, id]);
    return 'added';
  },
  remove(id: string): void {
    if (snapshot.includes(id)) write(snapshot.filter((x) => x !== id));
  },
  clear(): void {
    write([]);
  },
};

export function useCompare() {
  const ids = useSyncExternalStore(compareStore.subscribe, compareStore.getSnapshot);
  return {
    ids,
    isSelected: (id: string) => ids.includes(id),
    isFull: ids.length >= MAX_COMPARE,
    toggle: compareStore.toggle,
    remove: compareStore.remove,
    clear: compareStore.clear,
  };
}
