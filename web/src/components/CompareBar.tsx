import { Link } from 'react-router-dom';
import { MAX_COMPARE, useCompare } from '../utils/compareStore';

/** Sticky bar shown while the student has listings picked for comparison. */
export function CompareBar() {
  const { ids, clear } = useCompare();
  if (ids.length === 0) return null;
  return (
    <div className="compare-bar" role="region" aria-label="Compare selection">
      <span>
        {ids.length} of {MAX_COMPARE} picked to compare
      </span>
      <Link to="/student/compare" className="btn btn-small">
        Compare now
      </Link>
      <button type="button" className="btn btn-secondary btn-small" onClick={clear}>
        Clear
      </button>
    </div>
  );
}
