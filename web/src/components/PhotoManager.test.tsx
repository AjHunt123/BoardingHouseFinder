import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useState } from 'react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import * as upload from '../services/uploadService';
import { PhotoManager } from './PhotoManager';

function Harness({ start = [] as string[] }) {
  const [urls, setUrls] = useState(start);
  return (
    <>
      <PhotoManager urls={urls} onChange={setUrls} />
      <output data-testid="urls">{urls.join('|')}</output>
    </>
  );
}

afterEach(() => vi.restoreAllMocks());

describe('PhotoManager', () => {
  it('uploads chosen images and adds their links; the first one is the cover', async () => {
    vi.spyOn(upload, 'isUploadConfigured').mockReturnValue(true);
    vi.spyOn(upload, 'uploadImage').mockImplementation(async (f) => `https://cdn.test/${f.name}`);
    const user = userEvent.setup();
    render(<Harness />);
    const png = new File(['x'], 'front.png', { type: 'image/png' });
    const jpg = new File(['y'], 'room.jpg', { type: 'image/jpeg' });
    await user.upload(screen.getByLabelText('Choose photos'), [png, jpg]);
    await waitFor(() => expect(screen.getByTestId('urls')).toHaveTextContent('https://cdn.test/front.png|https://cdn.test/room.jpg'));
    expect(screen.getByText('Cover')).toBeInTheDocument();
  });

  it('shows a message for a wrong file type and a failed upload', async () => {
    vi.spyOn(upload, 'isUploadConfigured').mockReturnValue(true);
    vi.spyOn(upload, 'uploadImage').mockRejectedValue(new Error('room.jpg: upload failed.'));
    const user = userEvent.setup({ applyAccept: false });
    render(<Harness />);
    await user.upload(screen.getByLabelText('Choose photos'), [new File(['x'], 'notes.pdf', { type: 'application/pdf' }), new File(['y'], 'room.jpg', { type: 'image/jpeg' })]);
    expect(await screen.findByText(/notes.pdf: only PNG, JPEG or WebP/)).toBeInTheDocument();
    expect(await screen.findByText(/room.jpg: upload failed/)).toBeInTheDocument();
    expect(screen.getByTestId('urls')).toHaveTextContent('');
  });

  it('removes and reorders photos', async () => {
    vi.spyOn(upload, 'isUploadConfigured').mockReturnValue(true);
    const user = userEvent.setup();
    render(<Harness start={['https://a.test/1.jpg', 'https://a.test/2.jpg', 'https://a.test/3.jpg']} />);
    await user.click(screen.getByRole('button', { name: 'Move photo 2 earlier' }));
    expect(screen.getByTestId('urls')).toHaveTextContent('https://a.test/2.jpg|https://a.test/1.jpg|https://a.test/3.jpg');
    await user.click(screen.getByRole('button', { name: 'Remove photo 3' }));
    expect(screen.getByTestId('urls')).toHaveTextContent('https://a.test/2.jpg|https://a.test/1.jpg');
  });

  it('falls back to pasting a link when upload is not set up', async () => {
    vi.spyOn(upload, 'isUploadConfigured').mockReturnValue(false);
    const user = userEvent.setup();
    render(<Harness />);
    expect(screen.queryByLabelText('Choose photos')).not.toBeInTheDocument();
    expect(screen.getByText(/not switched on yet/i)).toBeInTheDocument();
    await user.type(screen.getByLabelText('Image link'), 'http://bad.test/a.jpg');
    await user.click(screen.getByRole('button', { name: 'Add link' }));
    expect(screen.getByText(/must start with https/)).toBeInTheDocument();
    await user.clear(screen.getByLabelText('Image link'));
    await user.type(screen.getByLabelText('Image link'), 'https://good.test/a.jpg');
    await user.click(screen.getByRole('button', { name: 'Add link' }));
    expect(screen.getByTestId('urls')).toHaveTextContent('https://good.test/a.jpg');
  });
});
