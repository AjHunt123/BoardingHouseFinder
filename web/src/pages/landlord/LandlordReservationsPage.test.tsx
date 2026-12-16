import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { fakeServer, route } from '../../test/fakeServer';
import type { Reservation } from '../../types/api';
import { LandlordReservationsPage } from './LandlordReservationsPage';

const pending: Reservation = {
  id: 'res-1', boardingHouseId: 'h1', boardingHouseName: 'Sunrise', roomId: 'r1', roomLabel: 'Double room',
  monthlyPrice: 4800, status: 'PENDING', message: 'I am a 3rd year student', studentName: 'Maria Santos',
};
const approved: Reservation = { ...pending, id: 'res-2', status: 'APPROVED', studentName: 'Juan Cruz', studentContactNumber: '0917 000 0000' };

afterEach(() => vi.restoreAllMocks());

function renderPage(list: Reservation[], postBody: unknown = {}) {
  const calls = fakeServer(route('GET', '/api/landlord/reservations', { body: list }), route('POST', /\/(approve|decline|complete)$/, { body: postBody }));
  render(
    <MemoryRouter>
      <LandlordReservationsPage />
    </MemoryRouter>,
  );
  return calls;
}

describe('LandlordReservationsPage', () => {
  it('asks for the pending requests first and hides the contact number until approval', async () => {
    const calls = renderPage([pending]);
    expect(await screen.findByText('Maria Santos')).toBeInTheDocument();
    expect(calls[0].search.get('status')).toBe('PENDING');
    expect(screen.getByText(/shown once you approve/i)).toBeInTheDocument();
  });

  it('approves a request', async () => {
    const user = userEvent.setup();
    const calls = renderPage([pending]);
    await user.click(await screen.findByRole('button', { name: 'Approve' }));
    expect(calls.some((c) => c.method === 'POST' && c.path === '/api/landlord/reservations/res-1/approve')).toBe(true);
    expect(await screen.findByText(/Approved Maria Santos/)).toBeInTheDocument();
  });

  it('tells the landlord the email was sent', async () => {
    const user = userEvent.setup();
    renderPage([pending], { ...pending, status: 'APPROVED', emailStatus: 'SENT' });
    await user.click(await screen.findByRole('button', { name: 'Approve' }));
    expect(await screen.findByText(/An email was sent to the student/)).toBeInTheDocument();
  });

  it('still approves when the email service is down and says so', async () => {
    const user = userEvent.setup();
    renderPage([pending], { ...pending, status: 'APPROVED', emailStatus: 'FAILED' });
    await user.click(await screen.findByRole('button', { name: 'Approve' }));
    expect(await screen.findByText(/Approved Maria Santos/)).toBeInTheDocument();
    expect(screen.getByText(/email service is not responding/i)).toBeInTheDocument();
  });

  it('declines with an optional note', async () => {
    const user = userEvent.setup();
    const calls = renderPage([pending]);
    await user.click(await screen.findByRole('button', { name: 'Decline' }));
    await user.type(screen.getByLabelText(/reason for the student/i), 'Room is reserved');
    await user.click(screen.getByRole('button', { name: /confirm decline/i }));
    expect(calls.find((c) => c.path.endsWith('/decline'))?.body).toEqual({ note: 'Room is reserved' });
  });

  it('shows the contact number once approved and can complete the stay', async () => {
    const user = userEvent.setup();
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    const calls = renderPage([approved]);
    const card = (await screen.findByText('Juan Cruz')).closest('li')!;
    expect(within(card).getByText(/0917 000 0000/)).toBeInTheDocument();
    await user.click(within(card).getByRole('button', { name: /mark as completed/i }));
    expect(calls.some((c) => c.path === '/api/landlord/reservations/res-2/complete')).toBe(true);
  });

  it('switches the filter', async () => {
    const user = userEvent.setup();
    const calls = renderPage([]);
    await user.click(await screen.findByRole('tab', { name: 'Approved' }));
    expect(calls.at(-1)?.search.get('status')).toBe('APPROVED');
  });
});
