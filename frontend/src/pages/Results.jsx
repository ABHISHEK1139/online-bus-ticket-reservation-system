import { useEffect, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import api, { errorMessage } from '../api/axios.js';
import { useAuth } from '../context/AuthContext.jsx';
import { formatBusType, formatMoney, formatTime } from '../utils/format.js';

export default function Results() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { user } = useAuth();

  const source = searchParams.get('source') || '';
  const destination = searchParams.get('destination') || '';
  const date = searchParams.get('date') || '';

  const [schedules, setSchedules] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError('');
    api
      .get('/api/schedules', { params: { source, destination, date } })
      .then((res) => {
        if (!cancelled) setSchedules(Array.isArray(res.data) ? res.data : []);
      })
      .catch((err) => {
        if (!cancelled) setError(errorMessage(err, 'Could not load buses. Is the backend running?'));
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [source, destination, date]);

  const selectSeats = (schedule) => {
    if (!user) {
      navigate('/login', { state: { from: `/seats/${schedule.id}` } });
      return;
    }
    navigate(`/seats/${schedule.id}`, { state: { schedule } });
  };

  return (
    <section>
      <h1>
        {source} → {destination}
      </h1>
      <p className="muted">
        Buses on {date} · <Link to="/">Change search</Link>
      </p>

      {loading && <p className="muted">Loading buses…</p>}
      {error && <p className="alert alert-error">{error}</p>}
      {!loading && !error && schedules.length === 0 && (
        <div className="card">
          <p>No buses found for this route and date. Try another date or route.</p>
        </div>
      )}

      <div className="results-list">
        {schedules.map((s) => (
          <article key={s.id} className="card schedule-card">
            <div className="schedule-main">
              <h3>{s.busNumber || `Bus #${s.busId}`}</h3>
              <p className="muted">
                {formatBusType(s.busType)}
                {s.totalSeats ? ` · ${s.totalSeats} seats` : ''}
              </p>
              <p className="schedule-times">
                <strong>{formatTime(s.departureTime)}</strong>
                <span className="muted"> {s.source || source} </span>
                <span aria-hidden="true">——→</span>
                <strong> {formatTime(s.arrivalTime)}</strong>
                <span className="muted"> {s.destination || destination}</span>
              </p>
            </div>
            <div className="schedule-side">
              <p className="fare">{formatMoney(s.fare)}</p>
              <p className="muted small">per seat</p>
              <button type="button" className="btn btn-primary" onClick={() => selectSeats(s)}>
                Select Seats
              </button>
            </div>
          </article>
        ))}
      </div>
    </section>
  );
}
