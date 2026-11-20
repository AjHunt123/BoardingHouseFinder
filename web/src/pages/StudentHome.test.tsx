import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthContext } from '../context/AuthContext';
import { makeAuth, makeUser } from '../test/fakeAuth';
import { fakeServer, route } from '../test/fakeServer';
import { amenities, campuses, cuenco, page, sunrise } from '../test/fixtures';
import { compareStore } from '../utils/compareStore';
import { StudentHome } from './StudentHome';

vi.mock('../components/ListingsMap', () => ({ ListingsMap: ({ points }: { points: unknown[] }) => <div data-testid="map">{points.length} pins</div> }));

function server(saved: string[] = []) {
  return fakeServer(
    route('GET', '/api/amenities', { body: amenities }),
    route('GET', '/api/campuses', { body: campuses }),
    route('GET', '/api/saved', { body: saved.map((id) => ({ ...sunrise, id })) }),
    route('GET', '/api/listings', { body: page([sunrise, cuenco]) }),
    route('PUT', /^\/api\/saved\//, { status: 204 }),
    route('DELETE', /^\/api\/saved\//, { status: 204 }),
  );
}

function renderPage(path = '/student') {
  render(
    <AuthContext.Provider value={makeAuth(makeUser('STUDENT'))}>
      <MemoryRouter initialEntries={[path]}>
        <StudentHome />
      </MemoryRouter>
    </AuthContext.Provider>,
  );
}

beforeEach(() => compareStore.clear());
afterEach(() => vi.restoreAllMocks());

describe('StudentHome (browse)', () => {
  it('shows the listings from the API with price, free slots and distance', async () => {
    server();
    renderPage();
    expect(await screen.findByText('Sunrise Boarding House (Demo)')).toBeInTheDocument();
    expect(screen.getByText('2 listing(s) found.')).toBeInTheDocument();
    expect(screen.getByText('Fully booked')).toBeInTheDocument();
    expect(screen.getAllByText(/149 m/).length).toBeGreaterThan(0);
  });

  it('sends the default campus (UC Banilad) with the first search', async () => {
    const calls = server();
    renderPage();
    await screen.findByText('Sunrise Boarding House (Demo)');
    const search = calls.find((c) => c.path === '/api/listings');
    expect(search?.search.get('campusId')).toBe('uc-banilad');
    expect(search?.search.get('size')).toBe('9');
  });

  it('sends the filters from the form when the student clicks Search', async () => {
    const user = userEvent.setup();
    const calls = server();
    renderPage();
    await screen.findByText('Sunrise Boarding House (Demo)');
    await user.type(screen.getByLabelText('Max price (₱)'), '4000');
    await user.selectOptions(screen.getByLabelText('Room type'), 'SINGLE');
    await user.click(screen.getByLabelText('Wi-Fi'));
    await user.click(screen.getByRole('button', { name: 'Search' }));
    await vi.waitFor(() => {
      const last = calls.filter((c) => c.path === '/api/listings').at(-1);
      expect(last?.search.get('maxPrice')).toBe('4000');
      expect(last?.search.get('roomType')).toBe('SINGLE');
      expect(last?.search.get('amenityIds')).toBe('wifi');
    });
  });

  it('switches to the map view', async () => {
    const user = userEvent.setup();
    server();
    renderPage();
    await screen.findByText('Sunrise Boarding House (Demo)');
    await user.click(screen.getByRole('button', { name: 'Map' }));
    expect(await screen.findByTestId('map')).toHaveTextContent('2 pins');
  });

  it('saves a listing with one click', async () => {
    const user = userEvent.setup();
    const calls = server();
    renderPage();
    const card = (await screen.findByText('Sunrise Boarding House (Demo)')).closest('article')!;
    await user.click(within(card).getByRole('button', { name: /save/i }));
    expect(within(card).getByRole('button', { name: /saved/i })).toBeInTheDocument();
    await vi.waitFor(() => expect(calls.some((c) => c.method === 'PUT' && c.path === '/api/saved/demo-house-01')).toBe(true));
  });

  it('picks listings to compare and shows the compare bar', async () => {
    const user = userEvent.setup();
    server();
    renderPage();
    const card = (await screen.findByText('Sunrise Boarding House (Demo)')).closest('article')!;
    await user.click(within(card).getByRole('button', { name: /compare/i }));
    expect(screen.getByRole('region', { name: 'Compare selection' })).toHaveTextContent('1 of 3');
  });

  it('warns when a 4th listing is picked for comparison', async () => {
    const user = userEvent.setup();
    compareStore.toggle('x');
    compareStore.toggle('y');
    compareStore.toggle('z');
    server();
    renderPage();
    const card = (await screen.findByText('Sunrise Boarding House (Demo)')).closest('article')!;
    await user.click(within(card).getByRole('button', { name: /compare/i }));
    expect(screen.getByText(/up to 3 listings/i)).toBeInTheDocument();
  });
});
