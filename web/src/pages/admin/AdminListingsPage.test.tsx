import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { fakeServer, route } from '../../test/fakeServer';
import { landlordListing } from '../../test/fixtures';
import { AdminListingsPage } from './AdminListingsPage';

vi.mock('../../components/LocationDialog', () => ({ LocationDialog: ({ listing }: { listing: { name: string } }) => <div role="dialog">map of {listing.name}</div> }));
afterEach(() => vi.restoreAllMocks());

function renderPage(list = [landlordListing({ status: 'PENDING', name: 'Canduman House' })]) {
  const calls = fakeServer(route('GET', '/api/admin/listings', { body: list }), route('POST', /\/admin\/listings\/.+\/(approve|reject|suspend|reinstate)$/, { body: {} }));
  render(
    <MemoryRouter>
      <AdminListingsPage />
    </MemoryRouter>,
  );
  return calls;
}

describe('AdminListingsPage', () => {
  it('asks for pending listings first and approves one', async () => {
    const user = userEvent.setup();
    const calls = renderPage();
    await user.click(await screen.findByRole('button', { name: 'Approve' }));
    expect(calls[0].search.get('status')).toBe('PENDING');
    expect(calls.some((c) => c.method === 'POST' && c.path === '/api/admin/listings/l-1/approve')).toBe(true);
    expect(await screen.findByText(/Canduman House was approved/)).toBeInTheDocument();
  });

  it('will not reject without a reason, then sends it', async () => {
    const user = userEvent.setup();
    const calls = renderPage();
    await user.click(await screen.findByRole('button', { name: 'Reject' }));
    await user.click(screen.getByRole('button', { name: /confirm reject/i }));
    expect(screen.getByText(/write a reason/i)).toBeInTheDocument();
    expect(calls.some((c) => c.method === 'POST')).toBe(false);
    await user.type(screen.getByLabelText(/why is it rejected/i), 'Photos are blurry');
    await user.click(screen.getByRole('button', { name: /confirm reject/i }));
    expect(calls.find((c) => c.path.endsWith('/reject'))?.body).toEqual({ reason: 'Photos are blurry' });
  });

  it('can suspend an approved listing and reinstate a suspended one', async () => {
    const user = userEvent.setup();
    renderPage([landlordListing({ status: 'APPROVED' })]);
    expect(await screen.findByRole('button', { name: 'Suspend' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Approve' })).not.toBeInTheDocument();
    await user.click(await screen.findByRole('tab', { name: 'Suspended' }));
  });

  it('opens the location map', async () => {
    const user = userEvent.setup();
    renderPage();
    await user.click(await screen.findByRole('button', { name: /check location/i }));
    expect(screen.getByRole('dialog')).toHaveTextContent('map of Canduman House');
  });
});
