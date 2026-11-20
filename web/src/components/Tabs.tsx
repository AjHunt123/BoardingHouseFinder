export interface TabOption {
  value: string;
  label: string;
}

/** A row of pill buttons used to filter a list by status. */
export function Tabs({ options, value, onChange, label }: { options: TabOption[]; value: string; onChange: (v: string) => void; label: string }) {
  return (
    <div className="tabs" role="tablist" aria-label={label}>
      {options.map((o) => (
        <button key={o.value} type="button" role="tab" aria-selected={value === o.value} className={value === o.value ? 'tab tab-active' : 'tab'} onClick={() => onChange(o.value)}>
          {o.label}
        </button>
      ))}
    </div>
  );
}
