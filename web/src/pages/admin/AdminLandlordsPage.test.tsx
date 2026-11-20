import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { fakeServer, route } from '../../test/fakeServer';
import { AdminLandlordsPage } from './AdminLandlordsPage';

const request = { id: 'v1', landlordId: 'uid-9', landlordName: 'Lito Landlord', landlordEmail: 'lito@x.test', status: 'PENDING', idDocumentUrl: 'https://d.test/id.jpg', notes: 'Owner since 2019' };
afterEach(() => vi.restoreAllMocks());

function renderPage() {
  const calls = fakeServer(route('GET', '/api/admin/landlords', { body: [request] }), route('POST', /\/admin\/landlords\/.+\/(verify|reject)$/, { body: {} }));
  render(
    <MemoryRouter>
      <AdminLandlordsPage />
    </MemoryRouter>,
  );
  return calls;
}

describe('AdminLandlordsPage', () => {
  it('shows the documents and verifies the landlord', async () => {
    const user = userEvent.setup();
    const calls = renderPage();
    expect(await screen.findByRole('link', { name: /open id document/i })).toHaveAttribute('href', 'https://d.test/id.jpg');
    await user.click(screen.getByRole('button', { name: 'Verify' }));
    expect(calls.some((c) => c.method === 'POST' && c.path === '/api/admin/landlords/uid-9/verify')).toBe(true);
    expect(await screen.findByText(/now verified/)).toBeInTheDocument();
  });

  it('rejects with a reason', async () => {
    const user = userEvent.setup();
    const calls = renderPage();
    await user.click(await screen.findByRole('button', { name: 'Reject' }));
    await user.type(screen.getByLabelText(/why is it rejected/i), 'ID is not readable');
    await user.click(screen.getByRole('button', { name: /confirm reject/i }));
    expect(calls.find((c) => c.path.endsWith('/reject'))?.body).toEqual({ reason: 'ID is not readable' });
  });
});
