import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { AuthContext } from '../context/AuthContext';
import { makeAuth } from '../test/fakeAuth';
import { RegisterPage } from './RegisterPage';

function renderPage(register = vi.fn().mockResolvedValue(undefined)) {
  render(
    <AuthContext.Provider value={makeAuth(null, { register })}>
      <MemoryRouter>
        <RegisterPage />
      </MemoryRouter>
    </AuthContext.Provider>,
  );
  return register;
}

async function fill(user: ReturnType<typeof userEvent.setup>, password: string, confirm: string) {
  await user.type(screen.getByLabelText('Full name'), 'Ana Cruz');
  await user.type(screen.getByLabelText('Email'), 'ana@test.com');
  await user.type(screen.getByLabelText('Password'), password);
  await user.type(screen.getByLabelText('Confirm password'), confirm);
  await user.click(screen.getByRole('button', { name: /create account/i }));
}

describe('RegisterPage', () => {
  it('does not register when the two passwords differ', async () => {
    const user = userEvent.setup();
    const register = renderPage();
    await fill(user, 'Secret123', 'Secret124');
    expect(await screen.findByText(/passwords do not match/i)).toBeInTheDocument();
    expect(register).not.toHaveBeenCalled();
  });

  it('registers when both passwords match', async () => {
    const user = userEvent.setup();
    const register = renderPage();
    await fill(user, 'Secret123', 'Secret123');
    expect(register).toHaveBeenCalledWith(expect.objectContaining({ email: 'ana@test.com', password: 'Secret123' }));
  });

  it('shows and hides the typed password', async () => {
    const user = userEvent.setup();
    renderPage();
    const box = screen.getByLabelText('Password');
    expect(box).toHaveAttribute('type', 'password');
    await user.click(screen.getByRole('button', { name: 'Show password' }));
    expect(box).toHaveAttribute('type', 'text');
    await user.click(screen.getByRole('button', { name: 'Hide password' }));
    expect(box).toHaveAttribute('type', 'password');
  });
});
