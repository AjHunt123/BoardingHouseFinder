/** A small two-column table for a map like { APPROVED: 7, PENDING: 1 }. */
export function CountTable({ title, counts }: { title: string; counts: Record<string, number> }) {
  return (
    <section className="card">
      <h3>{title}</h3>
      <table className="table">
        <tbody>
          {Object.entries(counts).map(([key, value]) => (
            <tr key={key}>
              <td>{key.charAt(0) + key.slice(1).toLowerCase()}</td>
              <td className="num">{value}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}
