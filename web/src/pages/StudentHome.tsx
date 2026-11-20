import { useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { CompareBar } from '../components/CompareBar';
import { ErrorBanner } from '../components/ErrorBanner';
import { FiltersPanel } from '../components/FiltersPanel';
import { InfoBanner } from '../components/InfoBanner';
import { ListingCard } from '../components/ListingCard';
import { ListingsMap } from '../components/ListingsMap';
import { Spinner } from '../components/Spinner';
import { useApi } from '../hooks/useApi';
import { useAuth } from '../hooks/useAuth';
import { useReferenceData } from '../hooks/useReferenceData';
import { useSaved } from '../hooks/useSaved';
import { api } from '../services/api';
import type { ListingSummary, PageResponse } from '../types/api';
import { useCompare } from '../utils/compareStore';
import { filtersToParams, filtersToQuery, parseFilters, type ListingFilters } from '../utils/filters';

/** Browse: search filters, results as cards or on the map, save and compare. */
export function StudentHome() {
  const { user } = useAuth();
  const [params, setParams] = useSearchParams();
  const filters = useMemo(() => parseFilters(params), [params]);
  const { amenities, campuses, defaultCampusId } = useReferenceData();
  const saved = useSaved();
  const compare = useCompare();
  const [notice, setNotice] = useState<string | null>(null);

  const query = filtersToQuery(filters, defaultCampusId);
  const queryKey = JSON.stringify(query);
  // Wait for the campus list so the first search already includes distances.
  const results = useApi(
    () => (campuses.length === 0 ? Promise.resolve(null) : api.get<PageResponse<ListingSummary>>('/api/listings', query)),
    [queryKey, campuses.length],
  );

  const apply = (next: ListingFilters) => setParams(filtersToParams(next));
  const page = results.data;
  const campusId = filters.campusId || defaultCampusId;

  function toggleCompare(id: string) {
    setNotice(compare.toggle(id) === 'full' ? 'You can compare up to 3 listings. Remove one first.' : null);
  }

  return (
    <>
      <div className="page-head">
        <h1>Find a boarding house</h1>
        <div className="segmented" role="group" aria-label="View">
          <button type="button" aria-pressed={filters.view === 'list'} onClick={() => apply({ ...filters, view: 'list' })}>
            List
          </button>
          <button type="button" aria-pressed={filters.view === 'map'} onClick={() => apply({ ...filters, view: 'map', page: 0 })}>
            Map
          </button>
        </div>
      </div>
      <p className="muted">Hi {user?.fullName}. Every listing here was checked by an administrator.</p>

      <FiltersPanel filters={filters} amenities={amenities} campuses={campuses} defaultCampusId={defaultCampusId} onApply={apply} />

      <ErrorBanner message={results.error ?? saved.error} />
      {notice && <InfoBanner tone="warning">{notice}</InfoBanner>}
      {(results.loading || !page) && !results.error && <Spinner label="Searching" />}

      {page && (
        <>
          <p className="muted" aria-live="polite">
            {page.totalItems === 0 ? 'No listings match. Try fewer filters.' : `${page.totalItems} listing(s) found.`}
          </p>

          {filters.view === 'map' ? (
            <ListingsMap points={page.items} campuses={campuses} campusId={campusId} height={520} />
          ) : (
            <>
              <div className="card-grid">
                {page.items.map((listing) => (
                  <ListingCard
                    key={listing.id}
                    listing={listing}
                    saved={saved.isSaved(listing.id)}
                    onToggleSave={() => saved.toggle(listing.id)}
                    compared={compare.isSelected(listing.id)}
                    onToggleCompare={() => toggleCompare(listing.id)}
                  />
                ))}
              </div>
              {page.totalPages > 1 && (
                <nav className="pager" aria-label="Pages">
                  <button
                    type="button"
                    className="btn btn-secondary"
                    disabled={filters.page === 0}
                    onClick={() => apply({ ...filters, page: filters.page - 1 })}
                  >
                    Previous
                  </button>
                  <span>
                    Page {filters.page + 1} of {page.totalPages}
                  </span>
                  <button
                    type="button"
                    className="btn btn-secondary"
                    disabled={filters.page + 1 >= page.totalPages}
                    onClick={() => apply({ ...filters, page: filters.page + 1 })}
                  >
                    Next
                  </button>
                </nav>
              )}
            </>
          )}
        </>
      )}
      <CompareBar />
    </>
  );
}
