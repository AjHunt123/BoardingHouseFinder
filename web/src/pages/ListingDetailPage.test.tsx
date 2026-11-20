import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { fakeServer, route } from '../test/fakeServer';
import { campuses, sunriseDetail } from '../test/fixtures';
import { ListingDetailPage } from './ListingDetailPage';

vi.mock('../components/ListingsMap', () => ({ ListingsMap: () => <div data-testid="map" /> }));

const reviews = [{ id: 'res-9', boardingHouseId: 'demo-house-01', authorName: 'Maria S.', rating: 5, reviewText: 'Very clean.', createdAt: '2026-11-01T00:00:00Z' }];

function renderPage(reserveReply: { status?: number; body?: unknown } = { status: 201, body: { id: 'new' } }, listing = sunriseDetail) {
  const calls = fakeServer(
    route('GET', '/api/listings/demo-house-01', { body: listing }),
    route('GET', '/api/listings/demo-house-01/reviews', { body: reviews }),
    route('GET', '/api/campuses', { body: campuses }),
    route('GET', '/api/saved', { body: [] }),
    route('POST', '/api/reservations', reserveReply),
    route('POST', '/api/reports', { status: 201, body: {} }),
  );
  render(
    <MemoryRouter initialEntries={['/student/listings/demo-house-01']}>
      <Routes>
        <Route path="/student/listings/:id" element={<ListingDetailPage />} />
      </Routes>
    </MemoryRouter>,
  );
  return calls;
}

afterEach(() => vi.restoreAllMocks());

describe('ListingDetailPage', () => {
  it('shows photos, rooms, amenities, rules, distance and reviews', async () => {
    renderPage();
    expect(await screen.findByRole('heading', { name: 'Sunrise Boarding House (Demo)' })).toBeInTheDocument();
    expect(screen.getByAltText(/photo 1 of 3/)).toBeInTheDocument();
    expect(screen.getAllByText('Single room with fan').length).toBeGreaterThan(0);
    expect(screen.getByText('Wi-Fi')).toBeInTheDocument();
    expect(screen.getByText('No smoking.')).toBeInTheDocument();
    expect(screen.getByText('149 m')).toBeInTheDocument();
    expect(await screen.findByText('Very clean.')).toBeInTheDocument();
  });

  it('only offers rooms that still have a free slot', async () => {
    renderPage();
    const select = await screen.findByLabelText('Room');
    const options = Array.from((select as HTMLSelectElement).options).map((o) => o.textContent);
    expect(options).toHaveLength(1);
    expect(options[0]).toContain('Single room with fan');
  });

  it('sends a reservation request with the chosen room, date and message', async () => {
    const user = userEvent.setup();
    const calls = renderPage();
    await screen.findByLabelText('Room');
    await user.type(screen.getByLabelText(/message to the landlord/i), 'Hello!');
    await user.click(screen.getByRole('button', { name: /send reservation request/i }));
    expect(await screen.findByText(/request sent/i)).toBeInTheDocument();
    const sent = calls.find((c) => c.method === 'POST' && c.path === '/api/reservations');
    expect(sent?.body).toEqual({ listingId: 'demo-house-01', roomId: 'r-single', message: 'Hello!' });
  });

  it('shows the server message when the request is refused', async () => {
    const user = userEvent.setup();
    renderPage({ status: 409, body: { status: 409, message: 'You already have an active reservation for this room.' } });
    await screen.findByLabelText('Room');
    await user.click(screen.getByRole('button', { name: /send reservation request/i }));
    expect(await screen.findByRole('alert')).toHaveTextContent('already have an active reservation');
  });

  it('says so when the house is fully booked', async () => {
    renderPage(undefined, { ...sunriseDetail, rooms: sunriseDetail.rooms.map((r) => ({ ...r, availableSlots: 0 })), totalAvailableSlots: 0 });
    expect(await screen.findByText(/fully booked right now/i)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /send reservation request/i })).not.toBeInTheDocument();
  });

  it('reports a review', async () => {
    const user = userEvent.setup();
    const calls = renderPage();
    await user.click(await screen.findByRole('button', { name: 'Report this review' }));
    await user.click(screen.getByRole('button', { name: 'Send report' }));
    expect(await screen.findByText(/administrator will look/i)).toBeInTheDocument();
    expect(calls.find((c) => c.path === '/api/reports')?.body).toMatchObject({ targetType: 'REVIEW', targetId: 'res-9' });
  });

  it('shows a friendly message for a listing that is not available', async () => {
    fakeServer(
      route('GET', '/api/listings/demo-house-01', { status: 404, body: { status: 404, message: 'Listing not found.' } }),
      route('GET', /reviews$/, { status: 404, body: { status: 404, message: 'Listing not found.' } }),
      route('GET', '/api/campuses', { body: campuses }),
      route('GET', '/api/saved', { body: [] }),
    );
    render(
      <MemoryRouter initialEntries={['/student/listings/demo-house-01']}>
        <Routes>
          <Route path="/student/listings/:id" element={<ListingDetailPage />} />
        </Routes>
      </MemoryRouter>,
    );
    expect(await screen.findByText('This listing is not available.')).toBeInTheDocument();
  });
});
