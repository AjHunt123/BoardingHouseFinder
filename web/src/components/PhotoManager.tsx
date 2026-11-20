import { useRef, useState } from 'react';
import { isUploadConfigured, uploadImage, validateImage } from '../services/uploadService';

interface Props {
  urls: string[];
  onChange: (urls: string[]) => void;
  disabled?: boolean;
  max?: number;
}

const HTTPS = /^https:\/\/\S+$/;

/** Choose photos from the computer (PNG / JPEG / WebP) or paste a link. The first photo is the cover. */
export function PhotoManager({ urls, onChange, disabled, max = 10 }: Props) {
  const [uploading, setUploading] = useState(0);
  const [problems, setProblems] = useState<string[]>([]);
  const [link, setLink] = useState('');
  const urlsRef = useRef(urls);
  urlsRef.current = urls;
  const canUpload = isUploadConfigured();
  const room = max - urls.length - uploading;

  async function choose(files: FileList | null) {
    if (!files || files.length === 0) return;
    const list = Array.from(files);
    const found: string[] = [];
    const accepted = list.filter((f) => {
      const problem = validateImage(f);
      if (problem) found.push(problem);
      return !problem;
    });
    if (accepted.length > room) found.push(`You can add up to ${max} photos. Only the first ${Math.max(room, 0)} will be used.`);
    const batch = accepted.slice(0, Math.max(room, 0));
    setProblems(found);
    setUploading((n) => n + batch.length);
    await Promise.all(
      batch.map(async (file) => {
        try {
          const url = await uploadImage(file);
          onChange([...urlsRef.current, url]);
          urlsRef.current = [...urlsRef.current, url];
        } catch (e) {
          setProblems((p) => [...p, e instanceof Error ? e.message : `${file.name}: upload failed.`]);
        } finally {
          setUploading((n) => n - 1);
        }
      }),
    );
  }

  function move(i: number, by: number) {
    const next = [...urls];
    const j = i + by;
    if (j < 0 || j >= next.length) return;
    [next[i], next[j]] = [next[j], next[i]];
    onChange(next);
  }

  function addLink() {
    const value = link.trim();
    if (!HTTPS.test(value)) return setProblems(['The link must start with https://']);
    setProblems([]);
    onChange([...urls, value]);
    setLink('');
  }

  return (
    <div className="photo-manager">
      <p className="muted small">Add at least 3 photos to submit. The first photo is the cover shown to students.</p>
      <div className="photo-grid">
        {urls.map((url, i) => (
          <figure key={`${url}-${i}`} className="photo-tile">
            <img src={url} alt={`Photo ${i + 1}`} />
            {i === 0 && <span className="cover-tag">Cover</span>}
            {!disabled && (
              <div className="tile-actions">
                <button type="button" className="btn btn-secondary btn-small" onClick={() => move(i, -1)} disabled={i === 0} aria-label={`Move photo ${i + 1} earlier`}>
                  ◀
                </button>
                <button type="button" className="btn btn-secondary btn-small" onClick={() => move(i, 1)} disabled={i === urls.length - 1} aria-label={`Move photo ${i + 1} later`}>
                  ▶
                </button>
                <button type="button" className="btn btn-secondary btn-small" onClick={() => onChange(urls.filter((_, idx) => idx !== i))} aria-label={`Remove photo ${i + 1}`}>
                  Remove
                </button>
              </div>
            )}
          </figure>
        ))}
        {Array.from({ length: uploading }, (_, i) => (
          <div key={`up-${i}`} className="photo-tile photo-uploading" role="status">
            Uploading…
          </div>
        ))}
      </div>

      {problems.length > 0 && (
        <ul className="field-error" role="alert">
          {problems.map((p, i) => (
            <li key={i}>{p}</li>
          ))}
        </ul>
      )}

      {!disabled && room > 0 && (
        <>
          {canUpload ? (
            <label className="btn btn-secondary btn-small file-btn">
              📷 Add photos from your computer
              <input
                type="file"
                className="visually-hidden"
                accept="image/png,image/jpeg,image/webp"
                multiple
                aria-label="Choose photos"
                onChange={(e) => {
                  void choose(e.target.files);
                  e.target.value = '';
                }}
              />
            </label>
          ) : (
            <p className="banner banner-warning">
              Photo upload is not switched on yet (see <code>web/README.md</code>, “Photo upload”). For now you can paste image links below.
            </p>
          )}
          <details open={!canUpload}>
            <summary>Or paste an image link</summary>
            <div className="photo-link-row">
              <input value={link} onChange={(e) => setLink(e.target.value)} placeholder="https://…" aria-label="Image link" />
              <button type="button" className="btn btn-secondary btn-small" onClick={addLink}>
                Add link
              </button>
            </div>
          </details>
        </>
      )}
    </div>
  );
}
