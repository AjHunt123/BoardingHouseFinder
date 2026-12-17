import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { AuthContext } from '../../context/AuthContext';
import { makeAuth, makeUser } from '../../test/fakeAuth';
import { fakeServer, route } from '../../test/fakeServer';
import { amenities, campuses, landlordListing } from '../../test/fixtures';
import { ListingFormPage, buildBody } from './ListingFormPage';

vi.mock('../../components/LocationPicker', () => ({
  LocationPicker: ({ onPick }: { onPick: (a: number, b: number) => void }) => (
    <button type="button" onClick={() => onPick(10.3399, 123.9123)}>
      pick-on-map
    </button>
  ),
}));

const base = {
  name: 'Home',
  description: '',
  addressLine: '1 St',
  city: 'Cebu City',
  latitude: '10.34',
  longitude: '123.91',
  houseRules: '',
  geofenceRadiusM: '300',
  amenityIds: ['wifi'],
  photoUrls: ['https://a.test/1.jpg', '', ' https://a.test/2.jpg '],
};

afterEach(() => vi.restoreAllMocks());

describe('buildBody', () => {
  it('trims, drops empty photo rows and converts numbers', () => {
    const body = buildBody(base);
    expect(body).toMatchObject({ latitude: 10.34, longitude: 123.91, geofenceRadiusM: 300, photoUrls: ['https://a.test/1.jpg', 'https://a.test/2.jpg'] });
  });
  it('rejects bad input with a readable message', () => {
    expect(buildBody({ ...base, name: ' ' })).toMatch(/name/i);
    expect(buildBody({ ...base, latitude: '' })).toMatch(/location/i);
    expect(buildBody({ ...base, latitude: '120' })).toMatch(/latitude/i);
    expect(buildBody({ ...base, geofenceRadiusM: '10' })).toMatch(/radius/i);
    expect(buildBody({ ...base, photoUrls: ['http://insecure.test/a.jpg'] })).toMatch(/https/);
  });
});

function renderAt(path: string, ...handlers: Parameters<typeof fakeServer>) {
  return renderAs(true, path, ...handlers);
}

function renderAs(verified: boolean, path: string, ...handlers: Parameters<typeof fakeServer>) {
  const account = { ...makeUser('LANDLORD'), landlordVerificationStatus: verified ? ('VERIFIED' as const) : ('PENDING' as const) };
  const calls = fakeServer(route('GET', '/api/amenities', { body: amenities }), route('GET', '/api/campuses', { body: campuses }), ...handlers);
  render(
    <AuthContext.Provider value={makeAuth(account)}>
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route path="/landlord/listings/new" element={<ListingFormPage />} />
          <Route path="/landlord/listings/:id" element={<ListingFormPage />} />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  );
  return calls;
}

describe('ListingFormPage', () => {
  it('creates a draft, then opens it for editing with the rooms section', async () => {
    const user = userEvent.setup();
    const calls = renderAt(
      '/landlord/listings/new',
      route('POST', '/api/landlord/listings', { status: 201, body: landlordListing({ id: 'new-1', rooms: [] }) }),
      route('GET', '/api/landlord/listings/new-1', { body: landlordListing({ id: 'new-1', rooms: [] }) }),
    );
    await user.type(screen.getByLabelText('Name'), 'Cozy House');
    await user.type(screen.getByLabelText('Street address'), '5 Hill Rd');
    await user.click(screen.getByRole('button', { name: 'pick-on-map' }));
    await user.click(screen.getByRole('button', { name: /save and add rooms/i }));
    const post = calls.find((c) => c.method === 'POST' && c.path === '/api/landlord/listings');
    expect(post?.body).toMatchObject({ name: 'Cozy House', addressLine: '5 Hill Rd', latitude: 10.3399, longitude: 123.9123, geofenceRadiusM: 300 });
    expect(await screen.findByRole('heading', { name: 'Edit listing' })).toBeInTheDocument();
    expect(screen.getByRole('region', { name: 'Rooms' })).toBeInTheDocument();
  });

  it('does not call the server when the location is missing', async () => {
    const user = userEvent.setup();
    const calls = renderAt('/landlord/listings/new');
    await user.type(screen.getByLabelText('Name'), 'Cozy House');
    await user.type(screen.getByLabelText('Street address'), '5 Hill Rd');
    await user.click(screen.getByRole('button', { name: /save and add rooms/i }));
    expect(await screen.findByText(/set the location/i)).toBeInTheDocument();
    expect(calls.some((c) => c.method === 'POST')).toBe(false);
  });

  it('adds a room to an existing listing', async () => {
    const user = userEvent.setup();
    const updated = landlordListing({ rooms: [{ id: 'r2', roomType: 'DOUBLE', label: 'Double room', monthlyPrice: 4800, totalSlots: 2, availableSlots: 2 }] });
    const calls = renderAt(
      '/landlord/listings/l-1',
      route('GET', '/api/landlord/listings/l-1', { body: landlordListing({ rooms: [] }) }),
      route('POST', '/api/landlord/listings/l-1/rooms', { status: 201, body: updated }),
    );
    const rooms = await screen.findByRole('region', { name: 'Rooms' });
    expect(rooms).toHaveTextContent(/no rooms yet/i);
    await user.type(screen.getByLabelText('Name', { selector: '.room-form input' }), 'Double room');
    await user.type(screen.getByLabelText('Price per month (₱)'), '4800');
    await user.clear(screen.getByLabelText('Total slots'));
    await user.type(screen.getByLabelText('Total slots'), '2');
    await user.click(screen.getByRole('button', { name: 'Add room' }));
    expect(calls.find((c) => c.path.endsWith('/rooms'))?.body).toMatchObject({ label: 'Double room', monthlyPrice: 4800, totalSlots: 2 });
    expect(await screen.findByText(/Double room/)).toBeInTheDocument();
  });

  it('locks an archived listing', async () => {
    renderAt('/landlord/listings/l-1', route('GET', '/api/landlord/listings/l-1', { body: landlordListing({ status: 'ARCHIVED' }) }));
    expect(await screen.findByText(/cannot be edited/i)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /save changes/i })).not.toBeInTheDocument();
  });

  it('shows why a draft cannot be submitted yet (fewer than 3 photos)', async () => {
    renderAt('/landlord/listings/l-1', route('GET', '/api/landlord/listings/l-1', { body: landlordListing({ photos: ['https://x.test/1.jpg'] }) }));
    expect(await screen.findByText(/to submit: add at least 3 photos/i)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /submit for approval/i })).toBeDisabled();
  });

  it('submits a ready draft from the edit page', async () => {
    const user = userEvent.setup();
    const calls = renderAt(
      '/landlord/listings/l-1',
      route('GET', '/api/landlord/listings/l-1', { body: landlordListing() }),
      route('POST', '/api/landlord/listings/l-1/submit', { body: landlordListing({ status: 'PENDING' }) }),
    );
    await user.click(await screen.findByRole('button', { name: /submit for approval/i }));
    expect(calls.some((c) => c.method === 'POST' && c.path === '/api/landlord/listings/l-1/submit')).toBe(true);
    expect(await screen.findByText(/sent for approval/i)).toBeInTheDocument();
  });
});