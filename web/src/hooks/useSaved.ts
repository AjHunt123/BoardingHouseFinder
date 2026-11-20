import { useCallback, useEffect, useRef, useState } from 'react';
import { api } from '../services/api';
import type { ListingSummary } from '../types/api';

/** The student's saved listing ids, with an instant (optimistic) save/unsave that undoes itself on failure. */
export function useSaved() {
  const [ids, setIds] = useState<Set<string>>(new Set());
  const [error, setError] = useState<string | null>(null);
  const idsRef = useRef(ids);
  idsRef.current = ids;

  useEffect(() => {
    let active = true;
    api
      .get<ListingSummary[]>('/api/saved')
      .then((list) => {
        if (active) setIds(new Set(list.map((l) => l.id)));
      })
      .catch(() => undefined);
    return () => {
      active = false;
    };
  }, []);

  const flip = (id: string, saved: boolean) =>
    setIds((current) => {
      const next = new Set(current);
      if (saved) next.add(id);
      else next.delete(id);
      return next;
    });

  const toggle = useCallback(async (id: string) => {
    const wasSaved = idsRef.current.has(id);
    setError(null);
    flip(id, !wasSaved);
    try {
      if (wasSaved) await api.delete(`/api/saved/${id}`);
      else await api.put(`/api/saved/${id}`, {});
    } catch (e) {
      flip(id, wasSaved);
      setError(e instanceof Error ? e.message : 'Could not update your saved listings.');
    }
  }, []);

  return { isSaved: (id: string) => ids.has(id), toggle, error };
}
