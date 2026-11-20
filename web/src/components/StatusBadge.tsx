const TONES: Record<string, string> = {
  PENDING: 'badge-amber',
  APPROVED: 'badge-green',
  COMPLETED: 'badge-blue',
  DECLINED: 'badge-red',
  CANCELLED: 'badge-grey',
  DRAFT: 'badge-grey',
  REJECTED: 'badge-red',
  SUSPENDED: 'badge-red',
  ARCHIVED: 'badge-grey',
  VERIFIED: 'badge-green',
  OPEN: 'badge-amber',
  RESOLVED: 'badge-green',
  DISMISSED: 'badge-grey',
  ACTIVE: 'badge-green',
  DEACTIVATED: 'badge-grey',
};

export function StatusBadge({ status }: { status: string }) {
  return <span className={`badge ${TONES[status] ?? ''}`}>{status.charAt(0) + status.slice(1).toLowerCase()}</span>;
}
