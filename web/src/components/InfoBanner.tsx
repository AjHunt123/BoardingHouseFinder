import type { ReactNode } from 'react';

export function InfoBanner({ tone = 'info', children }: { tone?: 'info' | 'warning' | 'success'; children: ReactNode }) {
  return <div className={`banner banner-${tone}`}>{children}</div>;
}
