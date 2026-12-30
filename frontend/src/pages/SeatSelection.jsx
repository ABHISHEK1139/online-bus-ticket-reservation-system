import { useEffect, useMemo, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import api, { errorMessage } from '../api/axios.js';
import { useAuth } from '../context/AuthContext.jsx';
import { formatBusType, formatMoney, formatTime } from '../utils/format.js';

export default function SeatSelection() {
  const { scheduleId } = useParams();
  const location = useLocation();
  const navigate = useNavigate();
  const { user } = useAuth();
  const schedule = location.state?.schedule;

  const [seatInfo, setSeatInfo] = useState(null);
  const [selected, setSelected] = useState([]);
  const [passenger, setPassenger] = useState({
    passengerName: user?.name || '',
    passengerAge: '',
    passengerGender: 'MALE',
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    let cancelled = false;
    api
      .get(`/api/bookings/seats/${scheduleId}`)
      .then((res) => {
        if (!cancelled) setSeatInfo(res.data);
      })
      .catch((err) => {
        if (!cancelled) setError(errorMessage(err, 'Could not load the seat map.'));
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [scheduleId]);

  const booked = useMemo(() => new Set(seatInfo?.bookedSeats || []), [seatInfo]);
  const totalSeats = seatInfo?.totalSeats || schedule?.totalSeats || 0;
  const fare = seatInfo?.fare ?? schedule?.fare ?? 0;
  const totalFare = fare * selected.length;

  const toggleSeat = (seat) => {
    if (booked.has(seat)) return;
    setSelected((prev) =>
      prev.includes(seat) ? prev.filter((s) => s !== seat) : [...prev, seat].sort((a, b) => a - b)
    );
  };

  // Rows of 4 seats with an aisle gap after the 2nd seat: [1 2]  [3 4]
  const rows = [];
  for (let start = 1; start <= totalSeats; start += 4) {
    rows.push([start, start + 1, start + 2, start + 3].filter((s) => s <= totalSeats));
  }

  const handleBook = async (e) => {
    e.preventDefault();
    if (selected.length === 0) {
      setError('Please select at least one seat.');
      return;
    }
    setError('');
    setSubmitting(true);
    try {
      const res = await api.post('/api/bookings', {
        scheduleId: Number(scheduleId),
        seatNumbers: selected,
        passengerName: passenger.passengerName,
        passengerAge: Number(passenger.passengerAge),
        passengerGender: passenger.passengerGender,
      });
      navigate('/payment', {
        state: {
          bookingId: res.data.id,
          amount: res.data.totalFare ?? totalFare,
          pnr: res.data.pnr,
          seatNumbers: res.data.seatNumbers || selected,
        },
      });
    } catch (err) {
      setError(errorMessage(err, 'Booking failed. The seats may have just been taken.'));
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) return <p className="muted">Loading seat map…</p>;

  return (
    <section>
      <h1>Select your seats</h1>
      {schedule && (
        <p className="muted">
          {schedule.busNumber} · {formatBusType(schedule.busType)} · {schedule.source} →{' '}
          {schedule.destination} · {formatTime(schedule.departureTime)} –{' '}
          {formatTime(schedule.arrivalTime)}
          {schedule.travelDate ? ` · ${schedule.travelDate}` : ''}
        </p>
      )}
      {error && <p className="alert alert-error">{error}</p>}

      <div className="seat-layout">
        <div className="card seat-card">
          <div className="seat-legend">
            <span>
              <span className="seat seat-demo" /> Available
            </span>
            <span>
              <span className="seat seat-demo selected" /> Selected
            </span>
            <span>
              <span className="seat seat-demo booked" /> Booked
            </span>
          </div>
          <p className="driver-label muted small">Driver →</p>
          <div className="seat-grid">
            {rows.map((row, i) => (
              <div className="seat-row" key={i}>
                {row.map((seat, j) => (
                  <span key={seat} className="seat-cell">
                    {j === 2 && <span className="aisle" />}
                    <button
                      type="button"
                      className={`seat${booked.has(seat) ? ' booked' : ''}${
                        selected.includes(seat) ? ' selected' : ''
                      }`}
                      disabled={booked.has(seat)}
                      onClick={() => toggleSeat(seat)}
                      aria-label={`Seat ${seat}${booked.has(seat) ? ' (booked)' : ''}`}
                    >
                      {seat}
                    </button>
                  </span>
                ))}
              </div>
            ))}
          </div>
          {totalSeats === 0 && <p className="muted">No seat information available.</p>}
        </div>

        <form className="card booking-form" onSubmit={handleBook}>
          <h2>Passenger details</h2>
          <label className="field">
            <span>Passenger name</span>
            <input
              value={passenger.passengerName}
              onChange={(e) => setPassenger((p) => ({ ...p, passengerName: e.target.value }))}
              required
            />
          </label>
          <label className="field">
            <span>Age</span>
            <input
              type="number"
              min="1"
              max="120"
              value={passenger.passengerAge}
              onChange={(e) => setPassenger((p) => ({ ...p, passengerAge: e.target.value }))}
              required
            />
          </label>
          <label className="field">
            <span>Gender</span>
            <select
              value={passenger.passengerGender}
              onChange={(e) => setPassenger((p) => ({ ...p, passengerGender: e.target.value }))}
            >
              <option value="MALE">Male</option>
              <option value="FEMALE">Female</option>
              <option value="OTHER">Other</option>
            </select>
          </label>

          <div className="fare-summary">
            <p>
              Selected seats:{' '}
              <strong>{selected.length ? selected.join(', ') : 'None'}</strong>
            </p>
            <p>
              Fare per seat: <strong>{formatMoney(fare)}</strong>
            </p>
            <p className="total">
              Total: <strong>{formatMoney(totalFare)}</strong>
            </p>
          </div>

          <button
            type="submit"
            className="btn btn-primary btn-block"
            disabled={submitting || selected.length === 0}
          >
            {submitting ? 'Booking…' : 'Proceed to Book'}
          </button>
        </form>
      </div>
    </section>
  );
}
