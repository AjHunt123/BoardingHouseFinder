import { useEffect, useState } from 'react';
import { api } from '../services/api';
import type { Amenity, Campus } from '../types/api';

/** Amenities and campuses for the menus. The default campus is UC Banilad when it exists. */
export function useReferenceData() {
  const [amenities, setAmenities] = useState<Amenity[]>([]);
  const [campuses, setCampuses] = useState<Campus[]>([]);

  useEffect(() => {
    let active = true;
    api.get<Amenity[]>('/api/amenities').then((a) => active && setAmenities(a)).catch(() => undefined);
    api.get<Campus[]>('/api/campuses').then((c) => active && setCampuses(c)).catch(() => undefined);
    return () => {
      active = false;
    };
  }, []);

  const defaultCampusId = campuses.find((c) => c.id === 'uc-banilad')?.id ?? campuses[0]?.id;
  return { amenities, campuses, defaultCampusId };
}
