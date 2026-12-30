import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api, { errorMessage } from '../api/axios.js';
import { formatMoney } from '../utils/format.js';

export function statusBadge(status) {
  const key = String(status || '').toUpperCase();
  const cls =
    key === 'CONFIRMED' || key === 'SUCCESS'
      ? 'badge-success'
      : key === 'CANCELLED' || key === 'FAILED'
        ? 'badge-danger'
        : 'badge-warning';
  return <span className={`badge ${cls}`}>{key.replaceAll('_', ' ') || '-'}</span>;
}

export default function MyBookings() {
  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [cancellingId, setCancellingId] = useState(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await api.get('/api/bookings/my');
      setBookings(Array.isArray(res.data) ? res.data : []);
    } catch (err) {
      setError(errorMessage(err, 'Could not load your bookings.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const cancel = async (booking) => {
    if (!window.confirm(`Cancel booking ${booking.pnr || booking.id}?`)) return;
    setCancellingId(booking.id);
    setError('');
    setNotice('');
    try {
      await api.post(`/api/bookings/${booking.id}/cancel`);
      setNotice(`Booking ${booking.pnr || booking.id} cancelled.`);
      await load();
    } catch (err) {
      setError(errorMessage(err, 'Cancellation failed.'));
    } finally {
      setCancellingId(null);
    }
  };

  return (
    <section>
      <h1>My Bookings</h1>
      {error && <p className="alert alert-error">{error}</p>}
      {notice && <p className="alert alert-success">{notice}</p>}
      {loading && <p className="muted">Loading bookings…</p>}

      {!loading && bookings.length === 0 && !error && (
        <div className="card">
          <p>You have no bookings yet.</p>
          <p>
            <Link to="/">Search buses</Link> to book your first ticket.
          </p>
        </div>
      )}

      {bookings.length > 0 && (
        <div className="card table-card">
          <table className="table">
            <thead>
              <tr>
                <th>PNR</th>
                <th>Schedule</th>
                <th>Seats</th>
                <th>Fare</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {bookings.map((b) => (
                <tr key={b.id}>
                  <td>
                    <strong>{b.pnr || '-'}</strong>
                  </td>
                  <td>
                    {b.source && b.destination
                      ? `${b.source} → ${b.destination}`
                      : `#${b.scheduleId}`}
                    {b.travelDate ? <div className="muted small">{b.travelDate}</div> : null}
                  </td>
                  <td>{Array.isArray(b.seatNumbers) ? b.seatNumbers.join(', ') : '-'}</td>
                  <td>{formatMoney(b.totalFare)}</td>
                  <td>
                    {statusBadge(b.status)}
                    {b.refundStatus && (
                      <div className="small">
                        {b.refundStatus === 'REFUNDED' ? 'Refunded' : 'Refund pending'} · {formatMoney(b.totalFare)}
                      </div>
                    )}
                  </td>
                  <td>
                    <div className="button-row">
                      {b.status === 'CONFIRMED' && (
                        <Link to={`/ticket/${b.id}`} className="btn btn-small btn-ghost">
                          View Ticket
                        </Link>
                      )}
                      {b.status === 'PENDING_PAYMENT' && (
                        <Link to="/payment" className="btn btn-small btn-primary"
                          state={{ bookingId: b.id, amount: b.totalFare, pnr: b.pnr, seatNumbers: b.seatNumbers }}>
                          Pay now
                        </Link>
                      )}
                      {String(b.status).toUpperCase() !== 'CANCELLED' && (
                        <button
                          type="button"
                          className="btn btn-small btn-danger"
                          disabled={cancellingId === b.id}
                          onClick={() => cancel(b)}
                        >
                          {cancellingId === b.id ? 'Cancelling…' : 'Cancel'}
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
