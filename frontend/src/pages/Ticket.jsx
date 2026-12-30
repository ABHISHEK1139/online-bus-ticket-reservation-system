import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import api, { errorMessage } from '../api/axios.js';
import { formatMoney, formatTime } from '../utils/format.js';
import { statusBadge } from './MyBookings.jsx';

export default function Ticket() {
  const { bookingId } = useParams();
  const [booking, setBooking] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let cancelled = false;
    api
      .get(`/api/bookings/${bookingId}`)
      .then((res) => {
        if (!cancelled) setBooking(res.data);
      })
      .catch((err) => {
        if (!cancelled) setError(errorMessage(err, 'Could not load this ticket.'));
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [bookingId]);

  if (loading) return <p className="muted">Loading ticket…</p>;
  if (error) return <p className="alert alert-error">{error}</p>;
  if (!booking) return null;

  const rows = [
    ['Passenger', booking.passengerName],
    [
      'Age / Gender',
      [booking.passengerAge, booking.passengerGender].filter(Boolean).join(' / ') || null,
    ],
    [
      'Route',
      booking.source && booking.destination
        ? `${booking.source} → ${booking.destination}`
        : `Schedule #${booking.scheduleId}`,
    ],
    ['Travel date', booking.travelDate],
    [
      'Departure – Arrival',
      booking.departureTime
        ? `${formatTime(booking.departureTime)} – ${formatTime(booking.arrivalTime)}`
        : null,
    ],
    ['Bus', booking.busNumber],
    [
      'Seat numbers',
      Array.isArray(booking.seatNumbers) ? booking.seatNumbers.join(', ') : null,
    ],
    ['Total fare', formatMoney(booking.totalFare)],
    ['Booked on', booking.createdAt ? String(booking.createdAt).replace('T', ' ').slice(0, 16) : null],
  ].filter(([, value]) => value !== null && value !== undefined && value !== '');

  return (
    <section>
      <h1>E-Ticket</h1>
      <div className="card ticket-card">
        <div className="ticket-head">
          <div>
            <p className="muted small">PNR</p>
            <p className="pnr">{booking.pnr || '-'}</p>
          </div>
          <div>{statusBadge(booking.status)}</div>
        </div>
        <dl className="detail-list">
          {rows.map(([label, value]) => (
            <div key={label}>
              <dt>{label}</dt>
              <dd>{value}</dd>
            </div>
          ))}
        </dl>
        <p className="muted small">
          Please carry a valid ID proof while travelling. Report at the boarding point 15 minutes
          before departure.
        </p>
      </div>
      <div className="button-row no-print">
        <button type="button" className="btn btn-primary" onClick={() => window.print()}>
          Print Ticket
        </button>
        <Link to="/my-bookings" className="btn btn-ghost">
          Back to My Bookings
        </Link>
      </div>
    </section>
  );
}
