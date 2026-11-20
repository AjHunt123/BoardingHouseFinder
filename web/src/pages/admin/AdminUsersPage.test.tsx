import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { fakeServer, route } from '../../test/fakeServer';
import { AdminUsersPage } from './AdminUsersPage';

const users = [
  { uid: 'a', email: 'admin@x.test', fullName: 'Admin One', role: 'ADMIN', accountStatus: 'ACTIVE' },
  { uid: 's', email: 'maria@x.test', fullName: 'Maria Santos', role: 'STUDENT', accountStatus: 'ACTIVE' },
  { uid: 'b', email: 'bad@x.test', fullName: 'Bad Actor', role: 'STUDENT', accountStatus: 'SUSPENDED', statusNote: 'Spam' },
];
afterEach(() => vi.restoreAllMocks());

function renderPage() {
  const calls = fakeServer(route('GET', '/api/admin/users', { body: users }), route('POST', /\/admin\/users\/.+\/(suspend|deactivate|reactivate)$/, { body: {} }));
  render(
    <MemoryRouter>
      <AdminUsersPage />
    </MemoryRouter>,
  );
  return calls;
}
const row = async (name: string) => (await screen.findByText(name)).closest('li')!;

describe('AdminUsersPage', () => {
  it('never offers actions on administrators', async () => {
    renderPage();
    expect(within(await row('Admin One')).queryByRole('button')).not.toBeInTheDocument();
  });

  it('suspends an active user with a reason', async () => {
    const user = userEvent.setup();
    const calls = renderPage();
    await user.click(within(await row('Maria Santos')).getByRole('button', { name: 'Suspend' }));
    await user.type(screen.getByLabelText(/why is this account suspended/i), 'Fake reservations');
    await user.click(screen.getByRole('button', { name: /confirm suspend/i }));
    expect(calls.find((c) => c.path === '/api/admin/users/s/suspend')?.body).toEqual({ reason: 'Fake reservations' });
  });

  it('reactivates a suspended user', async () => {
    const user = userEvent.setup();
    const calls = renderPage();
    await user.click(within(await row('Bad Actor')).getByRole('button', { name: 'Reactivate' }));
    expect(calls.some((c) => c.path === '/api/admin/users/b/reactivate')).toBe(true);
  });

  it('sends the search text and filters to the server', async () => {
    const user = userEvent.setup();
    const calls = renderPage();
    await screen.findByText('Maria Santos');
    await user.type(screen.getByLabelText(/search by name or email/i), 'maria');
    await user.selectOptions(screen.getByLabelText('Role'), 'STUDENT');
    await user.click(screen.getByRole('button', { name: 'Search' }));
    const last = calls.filter((c) => c.method === 'GET' && c.path === '/api/admin/users').at(-1)!;
    expect(last.search.get('q')).toBe('maria');
    expect(last.search.get('role')).toBe('STUDENT');
  });
});
