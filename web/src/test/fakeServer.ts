import { vi } from 'vitest';

type Handler = (url: URL, init: RequestInit) => { status?: number; body?: unknown } | undefined;

/**
 * Replaces fetch with a tiny fake backend for page tests. Each handler sees the URL and returns a response,
 * or undefined to let the next handler try. Every call is recorded so tests can check what the page sent.
 */
export function fakeServer(...handlers: Handler[]) {
  const calls: Array<{ method: string; path: string; search: URLSearchParams; body?: unknown }> = [];
  vi.spyOn(globalThis, 'fetch').mockImplementation(async (input: RequestInfo | URL, init: RequestInit = {}) => {
    const url = new URL(String(input), 'http://localhost');
    const method = init.method ?? 'GET';
    const body = typeof init.body === 'string' ? JSON.parse(init.body) : undefined;
    calls.push({ method, path: url.pathname, search: url.searchParams, body });
    for (const handler of handlers) {
      const result = handler(url, init);
      if (result) {
        const status = result.status ?? 200;
        return new Response(status === 204 || result.body === undefined ? null : JSON.stringify(result.body), { status });
      }
    }
    return new Response(JSON.stringify({ status: 404, message: `No fake for ${method} ${url.pathname}` }), { status: 404 });
  });
  return calls;
}

export const route =
  (method: string, path: string | RegExp, reply: { status?: number; body?: unknown } | ((url: URL, init: RequestInit) => { status?: number; body?: unknown })): Handler =>
  (url, init) => {
    const m = init.method ?? 'GET';
    const matches = typeof path === 'string' ? url.pathname === path : path.test(url.pathname);
    if (m !== method || !matches) return undefined;
    return typeof reply === 'function' ? reply(url, init) : reply;
  };
