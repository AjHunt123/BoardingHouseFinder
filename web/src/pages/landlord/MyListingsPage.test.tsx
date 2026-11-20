import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { AuthContext } from '../../context/AuthContext';
import { makeAuth, makeUser } from '../../test/fakeAuth';
import { fakeServer, route } from '../../test/fakeServer';
import { landlordListing } from '../../test/fixtures';
import { MyListingsPage, submitBlocker } from './MyListingsPage';

function renderPage(verified: boolean, listings = [landlordListing()]) {
  const calls = fakeServer(route('GET', '/api/landlord/listings', { body: listings }), route('POST', /\/(submit|archive)$/, { body: {} }));
  const user = { ...makeUser('LANDLORD'), landlordVerificationStatus: verified ? ('VERIFIED' as const) : ('PENDING' as const) };
  render(
    <AuthContext.Provider value={makeAuth(user)}>
      <MemoryRouter>
        <MyListingsPage />
      </MemoryRouter>
    </AuthContext.Provider>,
  );
  return calls;
}

afterEach(() => vi.restoreAllMocks());

describe('submitBlocker', () => {
  it('explains what is missing', () => {
    expect(submitBlocker(landlordListing(), false)).toMatch(/verified/i);
    expect(submitBlocker(landlordListing({ photos: ['https://x.test/1.jpg'] }), true)).toMatch(/at least 3 photos/i);
    expect(submitBlocker(landlordListing({ rooms: [] }), true)).toMatch(/room/i);
    expect(submitBlocker(landlordListing(), true)).toBeNull();
  });
});

describe('MyListingsPage', () => {
  it('disables Submit for an unverified landlord and says why', async () => {
    renderPage(false);
    const card = (await screen.findByText('My Draft House')).closest('li')!;
    expect(within(card).getByRole('button', { name: /submit for approval/i })).toBeDisabled();
    expect(within(card).getByText(/must be verified/i)).toBeInTheDocument();
  });

  it('submits a complete draft for a verified landlord', async () => {
    const user = userEvent.setup();
    const calls = renderPage(true);
    await user.click(await screen.findByRole('button', { name: /submit for approval/i }));
    expect(calls.some((c) => c.method === 'POST' && c.path === '/api/landlord/listings/l-1/submit')).toBe(true);
    expect(await screen.findByText(/was sent for approval/i)).toBeInTheDocument();
  });

  it('shows the rejection reason on a rejected listing', async () => {
    renderPage(true, [landlordListing({ status: 'REJECTED', rejectionReason: 'Photos are blurry' })]);
    expect(await screen.findByText(/Photos are blurry/)).toBeInTheDocument();
  });

  it('archives after confirmation', async () => {
    const user = userEvent.setup();
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    const calls = renderPage(true);
    await user.click(await screen.findByRole('button', { name: 'Archive' }));
    expect(calls.some((c) => c.path === '/api/landlord/listings/l-1/archive')).toBe(true);
  });
});
