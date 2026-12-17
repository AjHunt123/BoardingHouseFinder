import { useState } from 'react';
import { isUploadConfigured, uploadImage, validateImage } from '../services/uploadService';

interface Props {
  label: string;
  url: string;
  onChange: (url: string) => void;
}

const HTTPS = /^https:\/\/\S+$/;

/** Pick one picture from the computer or phone (gallery or camera) and upload it. Pasting a link is a fallback. */
export function DocumentUpload({ label, url, onChange }: Props) {
  const [uploading, setUploading] = useState(false);
  const [problem, setProblem] = useState<string | null>(null);
  const canUpload = isUploadConfigured();

  async function choose(files: FileList | null) {
    const file = files?.[0];
    if (!file) return;
    const bad = validateImage(file);
    if (bad) return setProblem(bad);
    setProblem(null);
    setUploading(true);
    try {
      onChange(await uploadImage(file));
    } catch (e) {
      setProblem(e instanceof Error ? e.message : `${file.name}: upload failed.`);
    } finally {
      setUploading(false);
    }
  }

  return (
    <div className="document-upload">
      <span className="label-text">{label}</span>
      {url && HTTPS.test(url) && (
        <figure className="photo-tile">
          <img src={url} alt={label} />
        </figure>
      )}
      {uploading && <p role="status" className="muted small">Uploading…</p>}
      {problem && <p className="field-error" role="alert">{problem}</p>}
      {canUpload && (
        <div className="row-buttons">
          <label className="btn btn-secondary btn-small file-btn">
            {url ? '📷 Choose a different picture' : '📷 Choose a picture'}
            <input
              type="file"
              className="visually-hidden"
              accept="image/png,image/jpeg,image/webp"
              aria-label={`Choose ${label}`}
              disabled={uploading}
              onChange={(e) => {
                void choose(e.target.files);
                e.target.value = '';
              }}
            />
          </label>
          {url && (
            <button type="button" className="btn btn-secondary btn-small" onClick={() => onChange('')}>
              Remove
            </button>
          )}
        </div>
      )}
      {!canUpload && (
        <label>
          Picture upload is not switched on. Paste an image link instead
          <input value={url} onChange={(e) => onChange(e.target.value)} placeholder="https://…" aria-label={`${label} link`} />
        </label>
      )}
    </div>
  );
}
