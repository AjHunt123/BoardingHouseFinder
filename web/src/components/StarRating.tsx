/** Read-only stars, e.g. ★★★★☆ for 4. */
export function Stars({ value }: { value: number }) {
  // 4.5 shows 4 full stars (the number next to it gives the exact value); 4.8 rounds up to 5.
  const full = Math.max(0, Math.min(5, Math.floor(value + 0.25)));
  return (
    <span className="stars" aria-label={`${value} out of 5 stars`}>
      {'★'.repeat(full)}
      {'☆'.repeat(5 - full)}
    </span>
  );
}

/** Clickable 1 to 5 stars for writing a review. */
export function StarInput({ value, onChange }: { value: number; onChange: (value: number) => void }) {
  return (
    <div className="star-input" role="radiogroup" aria-label="Rating">
      {[1, 2, 3, 4, 5].map((n) => (
        <button
          key={n}
          type="button"
          role="radio"
          aria-checked={value === n}
          aria-label={`${n} star${n > 1 ? 's' : ''}`}
          className={n <= value ? 'star on' : 'star'}
          onClick={() => onChange(n)}
        >
          ★
        </button>
      ))}
    </div>
  );
}
