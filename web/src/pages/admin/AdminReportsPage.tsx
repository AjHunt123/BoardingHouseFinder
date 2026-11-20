import { useState } from 'react';
import { ErrorBanner } from '../../components/ErrorBanner';
import { InfoBanner } from '../../components/InfoBanner';
import { ReasonBox } from '../../components/ReasonBox';
import { Spinner } from '../../components/Spinner';
import { StatusBadge } from '../../components/StatusBadge';
import { Tabs } from '../../components/Tabs';
import { useApi } from '../../hooks/useApi';
import { api } from '../../services/api';
import type { ReportAction, ReportItem } from '../../types/api';
import { formatDate } from '../../utils/format';

const TABS = [
  { value: 'OPEN', label: 'Open' },
  { value: 'RESOLVED', label: 'Resolved' },
  { value: 'DISMISSED', label: 'Dismissed' },
];

const DONE: Record<ReportAction, string> = {
  DISMISS: 'Report dismissed.',
  HIDE_REVIEW: 'The review is hidden and the rating was recalculated.',
  SUSPEND_LISTING: 'The listing is suspended and hidden from students.',
};

export function AdminReportsPage() {
  const [status, setStatus] = useState('OPEN');
  const reports = useApi(() => api.get<ReportItem[]>('/api/admin/reports', { status }), [status]);
  const [asking, setAsking] = useState<{ id: string; action: ReportAction } | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);

  async function resolve(r: ReportItem, action: ReportAction, note: string) {
    setError(null);
    setSuccess(null);
    setBusyId(r.id);
    try {
      await api.post(`/api/admin/reports/${r.id}/resolve`, { action, note: note || undefined });
      setSuccess(DONE[action]);
      setAsking(null);
      reports.reload();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'The action failed.');
      reports.reload();
    } finally {
      setBusyId(null);
    }
  }

  const items = reports.data ?? [];
  return (
    <>
      <h1>Reports</h1>
      <Tabs label="Filter reports by status" options={TABS} value={status} onChange={setStatus} />
      <ErrorBanner message={reports.error ?? error} />
      {success && <InfoBanner tone="success">{success}</InfoBanner>}
      {reports.loading && !reports.data && <Spinner />}
      {reports.data && items.length === 0 && <p className="muted">No reports here.</p>}
      <ul className="reservation-list">
        {items.map((r) => {
          const actions: Array<{ action: ReportAction; label: string }> = [{ action: 'DISMISS', label: 'Dismiss' }];
          actions.push(r.targetType === 'REVIEW' ? { action: 'HIDE_REVIEW', label: 'Hide review' } : { action: 'SUSPEND_LISTING', label: 'Suspend listing' });
          return (
            <li key={r.id} className="card">
              <div className="page-head">
                <div>
                  <h3>
                    {r.targetType === 'REVIEW' ? 'Review' : 'Listing'}: {r.targetLabel ?? r.targetId}
                  </h3>
                  <p className="muted">
                    Reason: {r.reason}
                    {r.reporterName ? ` · reported by ${r.reporterName}` : ''}
                  </p>
                </div>
                <StatusBadge status={r.status} />
              </div>
              {r.details && <p className="small">{r.details}</p>}
              {r.resolutionNote && <p className="small">Note: {r.resolutionNote}</p>}
              <p className="small muted">Reported {formatDate(r.createdAt)}</p>
              {r.status === 'OPEN' && asking?.id !== r.id && (
                <div className="row-buttons">
                  {actions.map((a) => (
                    <button key={a.action} type="button" className={a.action === 'DISMISS' ? 'btn btn-secondary btn-small' : 'btn btn-small'} onClick={() => setAsking({ id: r.id, action: a.action })}>
                      {a.label}
                    </button>
                  ))}
                </div>
              )}
              {asking?.id === r.id && (
                <ReasonBox
                  label="Note for the record (optional)"
                  confirmLabel={`Confirm: ${actions.find((a) => a.action === asking.action)?.label}`}
                  required={false}
                  busy={busyId === r.id}
                  onConfirm={(note) => resolve(r, asking.action, note)}
                  onCancel={() => setAsking(null)}
                />
              )}
            </li>
          );
        })}
      </ul>
    </>
  );
}
