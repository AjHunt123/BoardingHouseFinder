/** BoardingHouse Finder logo: house + key + check mark, with the name beside it. */
export function LogoMark({ size = 48 }: { size?: number }) {
  return (
    <svg viewBox="0 0 100 100" width={size} height={size} aria-hidden="true" focusable="false">
      <path d="M20,23 V3 H34 V15" fill="none" stroke="#1C9AA8" strokeWidth={3.6} strokeLinecap="round" strokeLinejoin="round" />
      <path d="M74,9.5 H88.4 V23" fill="none" stroke="#F58A2E" strokeWidth={3.6} strokeLinecap="round" strokeLinejoin="round" />
      <path d="M14.5,32.6 L50.7,1.8 L95.7,34" fill="none" stroke="#F58A2E" strokeWidth={6.5} strokeLinecap="round" strokeLinejoin="round" />
      <path d="M21.8,36 L51,14 L81,38.5 V47" fill="none" stroke="#1C9AA8" strokeWidth={4.4} strokeLinecap="round" strokeLinejoin="round" />
      <path d="M23,39 V80 Q23,84.5 27.5,84.5 H82 Q92,84.5 92,74 V62" fill="none" stroke="#1C9AA8" strokeWidth={3.6} strokeLinecap="round" strokeLinejoin="round" />
      <path d="M44.5,40.5 V32 A7.5,7.5 0 0 1 59.5,32 V40.5 Z" fill="#F58A2E" />
      <path d="M52,25 V40.5 M44.5,33 H59.5" fill="none" stroke="#FFF4E8" strokeWidth={1.4} strokeLinecap="round" strokeLinejoin="round" />
      <path d="M25.5,47.2 H72.5 V50.4 H25.5 Z" fill="#F58A2E" />
      <path d="M33.5,57.5 H39.2 V66.5 H33.5 Z M40.7,57.5 H46.4 V66.5 H40.7 Z M31,69 H48 V71.6 H31 Z" fill="#F58A2E" />
      <path d="M55,57 Q55,55.8 56.2,55.8 H69.8 Q71,55.8 71,57 V83 H55 Z" fill="#F58A2E" />
      <path d="M61.4,70 a1.1,1.1 0 1,0 2.2,0 a1.1,1.1 0 1,0 -2.2,0" fill="#FFFFFF" />
      <path d="M77.6,50.5 L85.6,57.6 L98.5,41.5" fill="none" stroke="#F58A2E" strokeWidth={5.4} strokeLinecap="round" strokeLinejoin="round" />
      <path d="M-0.3000000000000007,47.5 a10.5,10.5 0 1,0 21.0,0 a10.5,10.5 0 1,0 -21.0,0" fill="#1C9AA8" />
      <path d="M5.0,34 a3.6,3.6 0 1,0 7.2,0 a3.6,3.6 0 1,0 -7.2,0" fill="none" stroke="#1C9AA8" strokeWidth={2.4} strokeLinecap="round" strokeLinejoin="round" />
      <path d="M6.8,56 H13.6 V84.5 H6.8 Z M13.6,69 H16.6 V72 H13.6 Z M13.6,75 H16.6 V78 H13.6 Z" fill="#1C9AA8" />
      <path d="M9.4,58 H11 V80 H9.4 Z" fill="#FFFFFF" />
    </svg>
  );
}

export function Logo({ size = 48, tagline = false }: { size?: number; tagline?: boolean }) {
  return (
    <span className="logo" aria-label="BoardingHouse Finder" role="img" style={{ ['--logo-size' as string]: `${size}px` }}>
      <LogoMark size={size} />
      <span className="logo-text" aria-hidden="true">
        <span className="logo-title">BOARDING HOUSE</span>
        <span className="logo-sub">FINDER</span>
      </span>
      {tagline && <span className="sr-only">Find, compare and reserve boarding houses near your campus.</span>}
    </span>
  );
}
