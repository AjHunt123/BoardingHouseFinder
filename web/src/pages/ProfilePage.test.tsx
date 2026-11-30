import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { AuthContext } from '../context/AuthContext';
import { makeAuth, makeUser } from '../test/fakeAuth';
import { fakeServer, route } from '../test/fakeServer';
import { ProfilePage } from './ProfilePage';

afterEach(() => vi.restoreAllMocks());

function renderPage(status = 200, body: unknown = {}) {
  const calls = fakeServer(route('PUT', '/api/users/me', { status, body }));
  const auth = makeAuth({ ...makeUser('STUDENT'), contactNumber: '09171234567' });
  render(
    <AuthContext.Provider value={auth}>
      <MemoryRouter>
        <ProfilePage />
      </MemoryRouter>
    </AuthContext.Provider>,
  );
  return { calls, auth };
}

describe('ProfilePage', () => {
  it('shows the current details and keeps the email read-only', () => {
    renderPage();
    expect(screen.getByLabelText(/full name/i)).toHaveValue('Test STUDENT');
    expect(screen.getByLabelText(/contact number/i)).toHaveValue('09171234567');
    expect(screen.getByLabelText(/email/i)).toBeDisabled();
  });

  it('saves the changes and refreshes the profile', async () => {
    const user = userEvent.setup();
    const { calls, auth } = renderPage();
    const name = screen.getByLabelText(/full name/i);
    await user.clear(name);
    await user.type(name, 'Maria Santos');
    await user.click(screen.getByRole('button', { name: /save changes/i }));
    expect(calls.find((c) => c.method === 'PUT')?.body).toMatchObject({ fullName: 'Maria Santos', contactNumber: '09171234567' });
    expect(auth.refreshProfile).toHaveBeenCalled();
    expect(await screen.findByText(/profile was saved/i)).toBeInTheDocument();
  });

  it('refuses an empty name and a bad phone number without calling the server', async () => {
    const user = userEvent.setup();
    const { calls } = renderPage();
    await user.clear(screen.getByLabelText(/full name/i));
    const phone = screen.getByLabelText(/contact number/i);
    await user.clear(phone);
    await user.type(phone, 'abc');
    await user.click(screen.getByRole('button', { name: /save changes/i }));
    expect(await screen.findByText(/enter your full name/i)).toBeInTheDocument();
    expect(screen.getByText(/7-20 digits/i)).toBeInTheDocument();
    expect(calls.some((c) => c.method === 'PUT')).toBe(false);
  });

  it('shows the server message when saving fails', async () => {
    const user = userEvent.setup();
    renderPage(400, { status: 400, message: 'Contact number looks invalid.' });
    await user.click(screen.getByRole('button', { name: /save changes/i }));
    expect(await screen.findByText(/contact number looks invalid/i)).toBeInTheDocument();
  });
});
