import { useState } from 'react';

interface Props {
  label: string;
  confirmLabel: string;
  /** True when the administrator must type a reason (the server needs one). */
  required?: boolean;
  busy?: boolean;
  onConfirm: (reason: string) => void;
  onCancel: () => void;
}

/** A small inline form that asks for a reason before a decision is sent. */
export function ReasonBox({ label, confirmLabel, required = true, busy, onConfirm, onCancel }: Props) {
  const [reason, setReason] = useState('');
  const [problem, setProblem] = useState<string | null>(null);
  return (
    <div className="form reason-box">
      <label>
        {label}
        <textarea value={reason} onChange={(e) => setReason(e.target.value)} rows={2} maxLength={500} />
      </label>
      {problem && <p className="field-error">{problem}</p>}
      <div className="row-buttons">
        <button
          type="button"
          className="btn btn-small"
          disabled={busy}
          onClick={() => {
            if (required && !reason.trim()) return setProblem('Please write a reason.');
            onConfirm(reason.trim());
          }}
        >
          {confirmLabel}
        </button>
        <button type="button" className="btn btn-secondary btn-small" onClick={onCancel}>
          Back
        </button>
      </div>
    </div>
  );
}
