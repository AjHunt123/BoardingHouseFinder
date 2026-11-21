import { afterEach, describe, expect, it, vi } from 'vitest';
import { isUploadConfigured, uploadImage, validateImage } from './uploadService';

afterEach(() => {
  vi.unstubAllEnvs();
  vi.restoreAllMocks();
});

const file = (name: string, type: string, size = 1000) => new File([new Uint8Array(size)], name, { type });

describe('validateImage', () => {
  it('accepts png, jpeg and webp', () => {
    ['image/png', 'image/jpeg', 'image/webp'].forEach((t) => expect(validateImage(file('a', t))).toBeNull());
  });
  it('rejects other types and huge files', () => {
    expect(validateImage(file('doc.pdf', 'application/pdf'))).toMatch(/only PNG, JPEG or WebP/);
    expect(validateImage(file('big.png', 'image/png', 11 * 1024 * 1024))).toMatch(/larger than/);
  });
});

describe('uploadImage', () => {
  it('is not configured without the env values', () => {
    // A developer's real web/.env.local must not change this test.
    vi.stubEnv('VITE_CLOUDINARY_CLOUD_NAME', '');
    vi.stubEnv('VITE_CLOUDINARY_UPLOAD_PRESET', '');
    expect(isUploadConfigured()).toBe(false);
  });

  it('uploads to Cloudinary and returns an optimised https link', async () => {
    vi.stubEnv('VITE_CLOUDINARY_CLOUD_NAME', 'democloud');
    vi.stubEnv('VITE_CLOUDINARY_UPLOAD_PRESET', 'unsigned1');
    const spy = vi
      .spyOn(globalThis, 'fetch')
      .mockResolvedValue(new Response(JSON.stringify({ secure_url: 'https://res.cloudinary.com/democloud/image/upload/v1/x.jpg' }), { status: 200 }));
    const url = await uploadImage(file('room.jpg', 'image/jpeg'));
    expect(url).toBe('https://res.cloudinary.com/democloud/image/upload/f_auto,q_auto,w_1280/v1/x.jpg');
    const [endpoint, init] = spy.mock.calls[0];
    expect(endpoint).toBe('https://api.cloudinary.com/v1_1/democloud/image/upload');
    const form = (init as RequestInit).body as FormData;
    expect(form.get('upload_preset')).toBe('unsigned1');
  });

  it('turns a Cloudinary error into a readable message', async () => {
    vi.stubEnv('VITE_CLOUDINARY_CLOUD_NAME', 'democloud');
    vi.stubEnv('VITE_CLOUDINARY_UPLOAD_PRESET', 'unsigned1');
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(new Response(JSON.stringify({ error: { message: 'Upload preset not found' } }), { status: 400 }));
    await expect(uploadImage(file('a.png', 'image/png'))).rejects.toThrow(/Upload preset not found/);
  });

  it('refuses a bad file before any network call', async () => {
    const spy = vi.spyOn(globalThis, 'fetch');
    await expect(uploadImage(file('a.gif', 'image/gif'))).rejects.toThrow(/only PNG/);
    expect(spy).not.toHaveBeenCalled();
  });
});
