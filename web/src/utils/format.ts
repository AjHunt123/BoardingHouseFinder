const peso = new Intl.NumberFormat('en-PH', { style: 'currency', currency: 'PHP', maximumFractionDigits: 0 });

/** 3500 -> "₱3,500" */
export function formatPeso(amount: number | undefined | null): string {
  return amount === undefined || amount === null ? '-' : peso.format(amount);
}

/** "2026-11-17T12:38:52Z" -> "Nov 17, 2026" */
export function formatDate(iso: string | undefined | null): string {
  if (!iso) return '';
  const date = new Date(iso);
  return Number.isNaN(date.getTime())
    ? ''
    : date.toLocaleDateString('en-US', { year: 'numeric', month: 'short', day: 'numeric' });
}

/** 149 -> "149 m", 1240 -> "1.2 km" */
export function formatDistance(meters: number | undefined | null): string {
  if (meters === undefined || meters === null) return '';
  return meters < 1000 ? `${Math.round(meters)} m` : `${(meters / 1000).toFixed(1)} km`;
}

/** "air-conditioning" -> "Air conditioning" */
export function amenityLabel(id: string): string {
  const text = id.replace(/-/g, ' ');
  return text.charAt(0).toUpperCase() + text.slice(1);
}

/** Today as YYYY-MM-DD in the user's own time zone (for the earliest allowed move-in date). */
export function todayIso(): string {
  return new Date().toLocaleDateString('en-CA');
}

/** "BEDSPACE" -> "Bedspace" */
export function roomTypeLabel(type: string): string {
  const text = type.toLowerCase();
  return text.charAt(0).toUpperCase() + text.slice(1);
}

export function roleLabelOf(role: string): string {
  return role.charAt(0) + role.slice(1).toLowerCase();
}

/** "just now", "5 min ago", "3 h ago", or the date for older times. */
export function timeAgo(iso: string | undefined | null, now: number = Date.now()): string {
  if (!iso) return 'never';
  const t = new Date(iso).getTime();
  if (Number.isNaN(t)) return 'never';
  const minutes = Math.floor((now - t) / 60000);
  if (minutes < 1) return 'just now';
  if (minutes < 60) return `${minutes} min ago`;
  const hours = Math.floor(minutes / 60);
  if (hours < 24) return `${hours} h ago`;
  return formatDate(iso);
}

/** "Nov 25, 2026, 2:05 PM" */
export function formatDateTime(iso: string | undefined | null): string {
  if (!iso) return '';
  const date = new Date(iso);
  return Number.isNaN(date.getTime())
    ? ''
    : date.toLocaleString('en-US', { year: 'numeric', month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit' });
}
