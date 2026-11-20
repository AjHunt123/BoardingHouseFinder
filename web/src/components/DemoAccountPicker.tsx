import { useId, useState } from 'react';
import type { DemoAccount } from '../types/api';

interface Props {
  accounts: DemoAccount[];
  /** Called with the chosen account. The parent only fills in the form; the user still clicks Login. */
  onPick: (account: DemoAccount) => void;
}

/** DEVELOPMENT ONLY: the parent shows this only when the demo-accounts endpoint exists. */
export function DemoAccountPicker({ accounts, onPick }: Props) {
  const id = useId();
  const [selected, setSelected] = useState('');

  return (
    <div className="demo-picker">
      <label htmlFor={id}>Demo account (development only)</label>
      <select
        id={id}
        value={selected}
        onChange={(event) => {
          const email = event.target.value;
          setSelected(email);
          const account = accounts.find((a) => a.email === email);
          if (account) onPick(account);
        }}
      >
        <option value="">Choose a demo account...</option>
        {accounts.map((account) => (
          <option key={account.email} value={account.email}>
            {account.label}
          </option>
        ))}
      </select>
      <small className="muted">Choosing one fills in the email and password. Then click Log in.</small>
    </div>
  );
}
