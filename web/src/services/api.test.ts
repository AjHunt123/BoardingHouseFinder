import { afterEach, describe, expect, it, vi } from 'vitest';
import { ApiError, apiFetch, setTokenProvider } from './api';

function mockFetch(status: number, body?: unknown, raw?: string) {
  return vi.spyOn(globalThis, 'fetch').mockImplementation(
    async () => new Response(raw ?? (body === undefined ? null : JSON.stringify(body)), { status }),
  );
}

afterEach(() => {
  vi.restoreAllMocks();
  setTokenProvider(async () => null);
});

describe('apiFetch', () => {
  it('sends the login token as a Bearer header', async () => {
    const fetchMock = mockFetch(200, { ok: true });
    setTokenProvider(async () => 'token-123');
    await apiFetch('/api/users/me');
    const init = fetchMock.mock.calls[0][1] as RequestInit;
    expect((init.headers as Record<string, string>).Authorization).toBe('Bearer token-123');
  });

  it('sends no token for public endpoints (auth: false)', async () => {
    const fetchMock = mockFetch(200, []);
    setTokenProvider(async () => 'token-123');
    await apiFetch('/api/dev/demo-accounts', { auth: false });
    const init = fetchMock.mock.calls[0][1] as RequestInit;
    expect((init.headers as Record<string, string>).Authorization).toBeUndefined();
  });

  it('builds the query string, joins arrays and skips empty values', async () => {
    const fetchMock = mockFetch(200, {});
    await apiFetch('/api/listings', { query: { q: 'sunrise', amenityIds: ['wifi', 'laundry'], maxPrice: undefined, size: 6, empty: '' } });
    expect(fetchMock.mock.calls[0][0]).toBe('/api/listings?q=sunrise&amenityIds=wifi%2Claundry&size=6');
  });

  it('does not send an empty list as a query value', async () => {
    const fetchMock = mockFetch(200, {});
    await apiFetch('/api/listings', { query: { amenityIds: [], q: 'a' } });
    expect(fetchMock.mock.calls[0][0]).toBe('/api/listings?q=a');
  });

  it('sends a JSON body with the right content type', async () => {
    const fetchMock = mockFetch(201, { uid: 'u1' });
    await apiFetch('/api/auth/register', { method: 'POST', body: { email: 'a@b.com' }, auth: false });
    const init = fetchMock.mock.calls[0][1] as RequestInit;
    expect((init.headers as Record<string, string>)['Content-Type']).toBe('application/json');
    expect(init.body).toBe('{"email":"a@b.com"}');
  });

  it('returns undefined for 204 No Content', async () => {
    mockFetch(204);
    await expect(apiFetch('/api/notifications/read-all', { method: 'POST' })).resolves.toBeUndefined();
  });

  it('turns an API error into ApiError with its message and field errors', async () => {
    mockFetch(400, { status: 400, message: 'Validation failed.', fieldErrors: { password: 'Too short' } });
    const error = await apiFetch('/api/auth/register').catch((e: unknown) => e);
    expect(error).toBeInstanceOf(ApiError);
    expect((error as ApiError).status).toBe(400);
    expect((error as ApiError).message).toBe('Validation failed.');
    expect((error as ApiError).fieldErrors).toEqual({ password: 'Too short' });
  });

  it('copes with an error that is not JSON', async () => {
    mockFetch(502, undefined, '<html>Bad gateway</html>');
    const error = await apiFetch('/api/x').catch((e: unknown) => e);
    expect((error as ApiError).status).toBe(502);
    expect((error as ApiError).message).toContain('HTTP 502');
  });

  it('explains a network failure', async () => {
    vi.spyOn(globalThis, 'fetch').mockRejectedValue(new TypeError('Failed to fetch'));
    const error = await apiFetch('/api/x').catch((e: unknown) => e);
    expect((error as ApiError).status).toBe(0);
    expect((error as ApiError).message).toMatch(/backend running/i);
  });
});
