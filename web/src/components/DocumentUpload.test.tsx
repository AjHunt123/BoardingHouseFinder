import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useState } from 'react';
import { describe, expect, it, vi } from 'vitest';
import { DocumentUpload } from './DocumentUpload';

vi.mock('../services/uploadService', () => ({
  isUploadConfigured: () => true,
  validateImage: (f: File) => (f.type === 'image/png' ? null : `${f.name}: only PNG, JPEG or WebP images are accepted.`),
  uploadImage: vi.fn(async () => 'https://res.test/id.png'),
}));

function Harness() {
  const [url, setUrl] = useState('');
  return (
    <>
      <DocumentUpload label="ID photo" url={url} onChange={setUrl} />
      <output aria-label="saved">{url}</output>
    </>
  );
}

describe('DocumentUpload', () => {
  it('uploads the chosen picture and shows a preview', async () => {
    const user = userEvent.setup();
    render(<Harness />);
    await user.upload(screen.getByLabelText('Choose ID photo'), new File(['x'], 'id.png', { type: 'image/png' }));
    expect(await screen.findByRole('img', { name: 'ID photo' })).toHaveAttribute('src', 'https://res.test/id.png');
    expect(screen.getByLabelText('saved')).toHaveTextContent('https://res.test/id.png');
    await user.click(screen.getByRole('button', { name: 'Remove' }));
    expect(screen.queryByRole('img')).not.toBeInTheDocument();
  });

  it('rejects a file that is not an image', async () => {
    const user = userEvent.setup({ applyAccept: false });
    render(<Harness />);
    await user.upload(screen.getByLabelText('Choose ID photo'), new File(['x'], 'id.pdf', { type: 'application/pdf' }));
    expect(await screen.findByRole('alert')).toHaveTextContent(/only PNG, JPEG or WebP/i);
  });
});
