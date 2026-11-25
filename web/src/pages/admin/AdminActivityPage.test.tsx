import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { fakeServer, route } from '../../test/fakeServer';
import { AdminActivityPage } from './AdminActivityPage';

const now = new Date().toISOString();
const people = [
  { uid: 'm', email: 'maria@x.test', fullName: 'Maria Santos', role: 'STUDENT', accountStatus: 'ACTIVE', online: true, lastSeen: now, lastLoginAt: now },
  { uid: 'j', email: 'juan@x.test', fullName: 'Juan Dela Cruz', role: 'LANDLORD', accountStatus: 'ACTIVE', online: false, lastSeen: '2026-11-01T00:00:00Z' },
];
const feed = [{ id: 'a1', uid: 'm', email: 'maria@x.test', role: 'STUDENT', action: 'Made a reservation request', timestamp: now }];
afterEach(() => vi.restoreAllMocks());

function renderPage() {
  const calls = fakeServer(
    route('GET', '/api/admin/presence', { body: people }),
    route('GET', '/api/admin/activity', { body: feed }),
    route('GET', /\/api\/admin\/activity\/users\/.+/, { body: [{ id: 'h1', uid: 'm', action: 'Signed in', timestamp: now }] }),
  );
  render(
    <MemoryRouter>
      <AdminActivityPage />
    </MemoryRouter>,
  );
  return calls;
}
const row = async (name: string) => (await screen.findByText(name)).closest('li')!;

describe('AdminActivityPage', () => {
  it('shows who is online and who is offline', async () => {
    renderPage();
    expect(within(await row('Maria Santos')).getByText('Online')).toBeInTheDocument();
    expect(within(await row('Juan Dela Cruz')).getByText('Offline')).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /1 online/i })).toBeInTheDocument();
  });

  it('can show online users only', async () => {
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Juan Dela Cruz');
    await user.click(screen.getByLabelText(/online only/i));
    expect(screen.queryByText('Juan Dela Cruz')).not.toBeInTheDocument();
    expect(screen.getByText('Maria Santos')).toBeInTheDocument();
  });

  it("shows one user's activity history", async () => {
    const user = userEvent.setup();
    const calls = renderPage();
    await user.click(within(await row('Maria Santos')).getByRole('button', { name: /view activity/i }));
    expect(await screen.findByText('Signed in')).toBeInTheDocument();
    expect(calls.some((c) => c.path === '/api/admin/activity/users/m')).toBe(true);
  });

  it('shows the recent activity feed', async () => {
    const user = userEvent.setup();
    renderPage();
    await user.click(screen.getByRole('tab', { name: /recent activity/i }));
    expect(await screen.findByText(/Made a reservation request/)).toBeInTheDocument();
  });
});
