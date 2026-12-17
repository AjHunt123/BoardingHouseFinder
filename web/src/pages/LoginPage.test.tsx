import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthContext } from '../context/AuthContext';
import { loadDemoAccounts } from '../services/authService';
import { makeAuth, makeUser } from '../test/fakeAuth';
import type { DemoAccount } from '../types/api';
import { LoginPage } from './LoginPage';

vi.mock('../services/authService', async (importOriginal) => ({
  ...(await importOriginal<typeof import('../services/authService')>()),
  loadDemoAccounts: vi.fn(),
}));

const demoAccounts: DemoAccount[] = [
  { label: 'Admin Account', email: 'admin@boardinghouse.com', password: 'Demo123!', role: 'ADMIN' },
  { label: 'Student Account 1', email: 'student1@gmail.com', password: 'Demo123!', role: 'STUDENT' },
];

function renderLogin(auth = makeAuth(null)) {
  render(
    <AuthContext.Provider value={auth}>
      <MemoryRouter initialEntries={['/login']}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/student" element={<div>Student home</div>} />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  );
  return auth;
}

beforeEach(() => {
  vi.mocked(loadDemoAccounts).mockResolvedValue(demoAccounts);
});

describe('LoginPage', () => {
  it('shows the demo selector when the backend offers demo accounts', async () => {
    renderLogin();
    expect(await screen.findByLabelText(/demo account/i)).toBeInTheDocument();
  });

  it('hides the demo selector when there are none (production)', async () => {
    vi.mocked(loadDemoAccounts).mockResolvedValue([]);
    renderLogin();
    await waitFor(() => expect(loadDemoAccounts).toHaveBeenCalled());
    expect(screen.queryByLabelText(/demo account/i)).not.toBeInTheDocument();
  });

  it('choosing a demo account fills the form but does NOT log in', async () => {
    const user = userEvent.setup();
    const auth = renderLogin();
    await user.selectOptions(await screen.findByLabelText(/demo account/i), 'student1@gmail.com');
    expect(screen.getByLabelText('Email')).toHaveValue('student1@gmail.com');
    expect(screen.getByLabelText('Password')).toHaveValue('Demo123!');
    expect(auth.login).not.toHaveBeenCalled();
  });

  it('logs in only after the user clicks Log in', async () => {
    const user = userEvent.setup();
    const auth = renderLogin();
    await user.selectOptions(await screen.findByLabelText(/demo account/i), 'student1@gmail.com');
    await user.click(screen.getByRole('button', { name: 'Log in' }));
    expect(auth.login).toHaveBeenCalledWith('student1@gmail.com', 'Demo123!');
  });

  it('shows the error when login fails', async () => {
    const user = userEvent.setup();
    renderLogin(makeAuth(null, { login: vi.fn().mockRejectedValue(new Error('Wrong email or password.')) }));
    await user.type(screen.getByLabelText('Email'), 'a@b.com');
    await user.type(screen.getByLabelText('Password'), 'nope');
    await user.click(screen.getByRole('button', { name: 'Log in' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Wrong email or password.');
  });

  it('shows a message such as "suspended" coming from the auth state', async () => {
    renderLogin(makeAuth(null, { error: 'Your account is suspended or deactivated.' }));
    expect(screen.getByRole('alert')).toHaveTextContent(/suspended/i);
    await screen.findByLabelText(/demo account/i); // let the demo list finish loading
  });

  it('redirects an already logged-in user to their home page', () => {
    renderLogin(makeAuth(makeUser('STUDENT')));
    expect(screen.getByText('Student home')).toBeInTheDocument();
  });
});

describe('LoginPage with Google', () => {
  it('starts Google sign-in from the button', async () => {
    const auth = renderLogin();
    await userEvent.setup().click(await screen.findByRole('button', { name: /continue with google/i }));
    expect(auth.loginWithGoogle).toHaveBeenCalled();
  });

  it('asks a new Google user to choose Student or Landlord', async () => {
    const auth = makeAuth(null, { pendingGoogle: { email: 'new@gmail.com', name: 'New Person' } });
    renderLogin(auth);
    const user = userEvent.setup();
    expect(await screen.findByText(/new@gmail.com/)).toBeInTheDocument();
    await user.click(screen.getByLabelText(/landlord with a boarding house/i));
    await user.click(screen.getByRole('button', { name: /continue/i }));
    await waitFor(() => expect(auth.completeGoogle).toHaveBeenCalledWith('LANDLORD', 'New Person', undefined));
  });

  it('shows and hides the password with the Show button', async () => {
    const user = userEvent.setup();
    renderLogin(makeAuth(null));
    const box = screen.getByLabelText('Password');
    expect(box).toHaveAttribute('type', 'password');
    await user.click(screen.getByRole('button', { name: 'Show password' }));
    expect(box).toHaveAttribute('type', 'text');
  });
});
