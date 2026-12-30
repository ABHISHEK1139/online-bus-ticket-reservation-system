import { useEffect, useRef, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import api, { errorMessage } from '../api/axios.js';
import { formatMoney, formatTime } from '../utils/format.js';
import { statusBadge } from './MyBookings.jsx';

export default function Ticket() {
  const ticket = useRef(null);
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

  if (booking.status !== 'CONFIRMED') {
    return (
      <section className="card">
        <h1>Ticket unavailable</h1>
        <p>Only confirmed bookings have a valid e-ticket.</p>
        <Link to="/my-bookings">Go to My Bookings</Link>
      </section>
    );
  }

  function download() {
    // React has already escaped the passenger and itinerary text in this element.
    const html = `<!doctype html><html lang="en"><meta charset="utf-8">
      <meta name="viewport" content="width=device-width,initial-scale=1">
      <title>KL Bus Reservation · E-ticket</title>
      <style>
        body{font:16px system-ui;color:#16334b;margin:2rem auto;max-width:42rem;padding:1rem}
        h1,.pnr{color:#075e56}.pnr{font:bold 1.6rem monospace;letter-spacing:.12em}
        dl div{display:flex;justify-content:space-between;border-bottom:1px solid #ddd;padding:.65rem 0}
        dd{font-weight:600;text-align:right;overflow-wrap:anywhere}.muted{color:#456}
      </style><h1>KL Bus Reservation · E-ticket</h1>${ticket.current.outerHTML}</html>`;
    const url = URL.createObjectURL(new Blob([html], { type: 'text/html;charset=utf-8' }));
    const link = document.createElement('a');
    link.href = url;
    link.download = `ticket-${booking.pnr}.html`;
    link.click();
    setTimeout(() => URL.revokeObjectURL(url), 30000);
  }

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
      <div className="card ticket-card" ref={ticket}>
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
        <button type="button" className="btn btn-primary" onClick={download}>
          Download E-Ticket
        </button>
        <button type="button" className="btn btn-ghost" onClick={() => window.print()}>
          Print Ticket
        </button>
        <Link to="/my-bookings" className="btn btn-ghost">
          Back to My Bookings
        </Link>
      </div>
    </section>
  );
}
