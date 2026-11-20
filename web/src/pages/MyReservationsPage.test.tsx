import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { fakeServer, route } from '../test/fakeServer';
import { reservations } from '../test/fixtures';
import { MyReservationsPage } from './MyReservationsPage';

function renderPage(reviewReply: { status?: number; body?: unknown } = { status: 201, body: {} }) {
  const calls = fakeServer(
    route('GET', '/api/reservations/mine', { body: reservations }),
    route('POST', /\/cancel$/, { body: {} }),
    route('POST', '/api/reviews', reviewReply),
  );
  render(
    <MemoryRouter>
      <MyReservationsPage />
    </MemoryRouter>,
  );
  return calls;
}

const itemFor = async (name: string) => (await screen.findByText(name)).closest('li')!;

afterEach(() => vi.restoreAllMocks());

describe('MyReservationsPage', () => {
  it('lists every reservation with its status and the landlord note', async () => {
    renderPage();
    expect(within(await itemFor('Sunrise Boarding House (Demo)')).getByText('Approved')).toBeInTheDocument();
    expect(within(await itemFor("Banilad Scholars' Lodge (Demo)")).getByText(/reserved for returning tenants/i)).toBeInTheDocument();
    expect(within(await itemFor('Kasambagan Budget Rooms (Demo)')).getByText('Pending')).toBeInTheDocument();
  });

  it('offers Cancel only for pending and approved reservations', async () => {
    renderPage();
    expect(within(await itemFor('Kasambagan Budget Rooms (Demo)')).getByRole('button', { name: 'Cancel' })).toBeInTheDocument();
    expect(within(await itemFor("Banilad Scholars' Lodge (Demo)")).queryByRole('button', { name: 'Cancel' })).not.toBeInTheDocument();
  });

  it('cancels after the student confirms', async () => {
    const user = userEvent.setup();
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    const calls = renderPage();
    await user.click(within(await itemFor('Kasambagan Budget Rooms (Demo)')).getByRole('button', { name: 'Cancel' }));
    expect(await screen.findByText('Reservation cancelled.')).toBeInTheDocument();
    expect(calls.some((c) => c.method === 'POST' && c.path === '/api/reservations/res-3/cancel')).toBe(true);
  });

  it('does nothing when the student changes their mind', async () => {
    const user = userEvent.setup();
    vi.spyOn(window, 'confirm').mockReturnValue(false);
    const calls = renderPage();
    await user.click(within(await itemFor('Kasambagan Budget Rooms (Demo)')).getByRole('button', { name: 'Cancel' }));
    expect(calls.some((c) => c.path.endsWith('/cancel'))).toBe(false);
  });

  it('offers a review only for an approved or completed stay', async () => {
    renderPage();
    expect(within(await itemFor('Sunrise Boarding House (Demo)')).getByRole('button', { name: 'Write a review' })).toBeInTheDocument();
    expect(within(await itemFor('Kasambagan Budget Rooms (Demo)')).queryByRole('button', { name: 'Write a review' })).not.toBeInTheDocument();
  });

  it('posts a review with the chosen stars', async () => {
    const user = userEvent.setup();
    const calls = renderPage();
    await user.click(within(await itemFor('Sunrise Boarding House (Demo)')).getByRole('button', { name: 'Write a review' }));
    await user.click(screen.getByRole('radio', { name: '4 stars' }));
    await user.type(screen.getByLabelText(/your review/i), 'Nice place');
    await user.click(screen.getByRole('button', { name: 'Post review' }));
    expect(await screen.findByText(/review is now visible/i)).toBeInTheDocument();
    expect(calls.find((c) => c.path === '/api/reviews')?.body).toEqual({ reservationId: 'res-1', rating: 4, reviewText: 'Nice place' });
  });

  it('asks for stars before posting', async () => {
    const user = userEvent.setup();
    const calls = renderPage();
    await user.click(within(await itemFor('Sunrise Boarding House (Demo)')).getByRole('button', { name: 'Write a review' }));
    await user.click(screen.getByRole('button', { name: 'Post review' }));
    expect(screen.getByRole('alert')).toHaveTextContent('Choose 1 to 5 stars');
    expect(calls.some((c) => c.path === '/api/reviews')).toBe(false);
  });

  it('explains when the stay was already reviewed', async () => {
    const user = userEvent.setup();
    renderPage({ status: 409, body: { status: 409, message: 'You already reviewed this stay.' } });
    await user.click(within(await itemFor('Sunrise Boarding House (Demo)')).getByRole('button', { name: 'Write a review' }));
    await user.click(screen.getByRole('radio', { name: '5 stars' }));
    await user.click(screen.getByRole('button', { name: 'Post review' }));
    expect(await screen.findByText('You already reviewed this stay.')).toBeInTheDocument();
  });
});
