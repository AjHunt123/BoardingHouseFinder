import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { fakeServer, route } from '../../test/fakeServer';
import { AdminReportsPage } from './AdminReportsPage';

const base = { status: 'OPEN', reason: 'Scam or suspicious', reporterName: 'Maria Santos' };
const reports = [
  { ...base, id: 'r1', targetType: 'LISTING', targetId: 'h1', targetLabel: 'Sunrise House' },
  { ...base, id: 'r2', targetType: 'REVIEW', targetId: 'rev1', targetLabel: 'Review by Juan C.' },
];
afterEach(() => vi.restoreAllMocks());

describe('AdminReportsPage', () => {
  it('offers only the actions that fit the target type and sends the choice', async () => {
    const user = userEvent.setup();
    const calls = fakeServer(route('GET', '/api/admin/reports', { body: reports }), route('POST', /\/resolve$/, { body: {} }));
    render(
      <MemoryRouter>
        <AdminReportsPage />
      </MemoryRouter>,
    );
    const listing = (await screen.findByText(/Sunrise House/)).closest('li')!;
    const review = screen.getByText(/Review by Juan C\./).closest('li')!;
    expect(within(listing).getByRole('button', { name: 'Suspend listing' })).toBeInTheDocument();
    expect(within(listing).queryByRole('button', { name: 'Hide review' })).not.toBeInTheDocument();
    expect(within(review).getByRole('button', { name: 'Hide review' })).toBeInTheDocument();

    await user.click(within(review).getByRole('button', { name: 'Hide review' }));
    await user.type(screen.getByLabelText(/note for the record/i), 'Offensive');
    await user.click(screen.getByRole('button', { name: /confirm: hide review/i }));
    expect(calls.find((c) => c.path === '/api/admin/reports/r2/resolve')?.body).toEqual({ action: 'HIDE_REVIEW', note: 'Offensive' });
    expect(await screen.findByText(/review is hidden/i)).toBeInTheDocument();
  });
});
