import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { AuthContext } from '../../context/AuthContext';
import { makeAuth, makeUser } from '../../test/fakeAuth';
import { fakeServer, route } from '../../test/fakeServer';
import { VerificationPage } from './VerificationPage';

vi.mock('../../services/uploadService', () => ({
  isUploadConfigured: () => true,
  validateImage: () => null,
  uploadImage: vi.fn(async () => 'https://res.test/id.jpg'),
}));

afterEach(() => vi.restoreAllMocks());

function renderPage(status: 'PENDING' | 'VERIFIED' | 'REJECTED', latest: { status?: number; body?: unknown }) {
  const calls = fakeServer(route('GET', '/api/landlord/verification', latest), route('POST', '/api/landlord/verification', { status: 201, body: {} }));
  const auth = makeAuth({ ...makeUser('LANDLORD'), landlordVerificationStatus: status });
  render(
    <AuthContext.Provider value={auth}>
      <MemoryRouter>
        <VerificationPage />
      </MemoryRouter>
    </AuthContext.Provider>,
  );
  return { calls, auth };
}

describe('VerificationPage', () => {
  it('shows the form when nothing was sent yet (404) and sends the uploaded picture', async () => {
    const user = userEvent.setup();
    const { calls, auth } = renderPage('PENDING', { status: 404, body: { status: 404, message: 'none' } });
    await user.upload(await screen.findByLabelText('Choose ID photo'), new File(['x'], 'id.jpg', { type: 'image/jpeg' }));
    await screen.findByRole('img', { name: 'ID photo' });
    await user.click(screen.getByRole('button', { name: /send for verification/i }));
    expect(calls.find((c) => c.method === 'POST')?.body).toMatchObject({ idDocumentUrl: 'https://res.test/id.jpg' });
    expect(auth.refreshProfile).toHaveBeenCalled();
    expect(await screen.findByText(/documents were sent/i)).toBeInTheDocument();
  });

  it('asks for the ID picture before sending', async () => {
    const user = userEvent.setup();
    const { calls } = renderPage('PENDING', { status: 404, body: { status: 404, message: 'none' } });
    await screen.findByLabelText('Choose ID photo');
    await user.click(screen.getByRole('button', { name: /send for verification/i }));
    expect(await screen.findByText(/add a picture of your id/i)).toBeInTheDocument();
    expect(calls.some((c) => c.method === 'POST')).toBe(false);
  });

  it('hides the form while a request is waiting', async () => {
    renderPage('PENDING', { body: { id: 'v1', status: 'PENDING', idDocumentUrl: 'https://drive.test/id.jpg' } });
    expect(await screen.findByText(/waiting for an administrator/i)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /send for verification/i })).not.toBeInTheDocument();
  });

  it('shows the rejection reason and lets the landlord apply again', async () => {
    renderPage('REJECTED', { body: { id: 'v1', status: 'REJECTED', remarks: 'ID is blurry', idDocumentUrl: 'https://drive.test/id.jpg' } });
    expect(await screen.findByText(/ID is blurry/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /send for verification/i })).toBeInTheDocument();
  });

  it('shows a verified landlord no form', async () => {
    renderPage('VERIFIED', { body: { id: 'v1', status: 'VERIFIED', idDocumentUrl: 'https://drive.test/id.jpg' } });
    expect(await screen.findByText(/you are verified/i)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /send for verification/i })).not.toBeInTheDocument();
  });
});