import { useState, type FormEvent } from 'react';
import { ErrorBanner } from '../../components/ErrorBanner';
import { InfoBanner } from '../../components/InfoBanner';
import { Spinner } from '../../components/Spinner';
import { StatusBadge } from '../../components/StatusBadge';
import { useApi } from '../../hooks/useApi';
import { useAuth } from '../../hooks/useAuth';
import { ApiError, api } from '../../services/api';
import type { VerificationRecord } from '../../types/api';
import { formatDate } from '../../utils/format';

const HTTPS = /^https:\/\/\S+$/;

export function VerificationPage() {
  const { user, refreshProfile } = useAuth();
  const latest = useApi<VerificationRecord | null>(() =>
    api.get<VerificationRecord>('/api/landlord/verification').catch((e: unknown) => {
      if (e instanceof ApiError && e.status === 404) return null; // nothing sent yet
      throw e;
    }),
  );
  const [idUrl, setIdUrl] = useState('');
  const [ownershipUrl, setOwnershipUrl] = useState('');
  const [notes, setNotes] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [sent, setSent] = useState(false);
  const [busy, setBusy] = useState(false);

  const verified = user?.landlordVerificationStatus === 'VERIFIED';
  const record = latest.data;
  const waiting = record?.status === 'PENDING';
  const canApply = !verified && !waiting;

  async function submit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    if (!HTTPS.test(idUrl.trim())) return setError('The ID link must start with https://');
    if (ownershipUrl.trim() && !HTTPS.test(ownershipUrl.trim())) return setError('The proof-of-ownership link must start with https://');
    setBusy(true);
    try {
      await api.post('/api/landlord/verification', {
        idDocumentUrl: idUrl.trim(),
        ownershipDocumentUrl: ownershipUrl.trim() || undefined,
        notes: notes.trim() || undefined,
      });
      setSent(true);
      setIdUrl('');
      setOwnershipUrl('');
      setNotes('');
      latest.reload();
      await refreshProfile();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not send your documents.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <h1>Landlord verification</h1>
      <p className="muted">An administrator checks that you are a real landlord before your listings can go live. Students never see these documents.</p>
      {latest.loading && !latest.data && !latest.error && <Spinner />}
      <ErrorBanner message={latest.error} />
      {verified && <InfoBanner tone="success">You are verified. You can submit listings for approval.</InfoBanner>}
      {sent && <InfoBanner tone="success">Thank you. Your documents were sent. An administrator will review them.</InfoBanner>}
      {waiting && !sent && <InfoBanner tone="warning">Your documents are waiting for an administrator.</InfoBanner>}
      {record?.status === 'REJECTED' && (
        <InfoBanner tone="warning">Your last request was rejected{record.remarks ? `: ${record.remarks}` : '.'} You can send new documents below.</InfoBanner>
      )}
      {record && (
        <section className="card" aria-label="Latest request">
          <div className="page-head">
            <h3>Latest request</h3>
            <StatusBadge status={record.status} />
          </div>
          <p className="small muted">Sent {formatDate(record.createdAt)}</p>
          <p className="small">
            <a href={record.idDocumentUrl} target="_blank" rel="noreferrer">
              ID document
            </a>
            {record.ownershipDocumentUrl && (
              <>
                {' · '}
                <a href={record.ownershipDocumentUrl} target="_blank" rel="noreferrer">
                  Proof of ownership
                </a>
              </>
            )}
          </p>
        </section>
      )}
      {canApply && !latest.loading && (
        <form className="card form" onSubmit={submit} aria-label="Send verification documents">
          <h2>Send your documents</h2>
          <p className="muted small">
            Upload a clear photo of a government ID (and, if you have one, proof that you own or manage the house) to any free image host, such as Google Drive set to “anyone with the link”, then paste the https:// links here.
          </p>
          <ErrorBanner message={error} />
          <label>
            Link to your ID photo
            <input value={idUrl} onChange={(e) => setIdUrl(e.target.value)} placeholder="https://…" />
          </label>
          <label>
            Link to proof of ownership (optional)
            <input value={ownershipUrl} onChange={(e) => setOwnershipUrl(e.target.value)} placeholder="https://…" />
          </label>
          <label>
            Notes for the administrator (optional)
            <textarea value={notes} onChange={(e) => setNotes(e.target.value)} rows={3} maxLength={500} />
          </label>
          <div className="row-buttons">
            <button type="submit" className="btn" disabled={busy}>
              {busy ? 'Sending...' : 'Send for verification'}
            </button>
          </div>
        </form>
      )}
    </>
  );
}
