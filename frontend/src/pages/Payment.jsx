import { useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import api, { errorMessage } from '../api/axios.js';
import { formatMoney } from '../utils/format.js';

const METHODS = [
  { value: 'UPI', label: 'UPI' },
  { value: 'CARD', label: 'Debit / Credit Card' },
  { value: 'NETBANKING', label: 'Net Banking' },
];

export default function Payment() {
  const location = useLocation();
  const { bookingId, amount, pnr, seatNumbers } = location.state || {};

  const [method, setMethod] = useState('UPI');
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (!bookingId) {
    return (
      <section>
        <h1>Payment</h1>
        <div className="card">
          <p>No booking selected for payment.</p>
          <p>
            <Link to="/my-bookings">Go to My Bookings</Link> or <Link to="/">search buses</Link>.
          </p>
        </div>
      </section>
    );
  }

  const handlePay = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const res = await api.post('/api/payments', { bookingId, amount, method });
      setResult(res.data);
    } catch (err) {
      setError(errorMessage(err, 'Payment failed. Please try again.'));
    } finally {
      setSubmitting(false);
    }
  };

  if (result) {
    return (
      <section>
        <h1>Payment successful</h1>
        <div className="card success-card">
          <p className="success-mark">✓</p>
          <p>
            Your booking{pnr ? (
              <>
                {' '}
                with PNR <strong>{pnr}</strong>
              </>
            ) : (
              ''
            )}{' '}
            is confirmed.
          </p>
          <dl className="detail-list">
            <div>
              <dt>Amount paid</dt>
              <dd>{formatMoney(result.amount ?? amount)}</dd>
            </div>
            <div>
              <dt>Status</dt>
              <dd>
                <span className="badge badge-success">{result.status}</span>
              </dd>
            </div>
            <div>
              <dt>Transaction reference</dt>
              <dd>{result.transactionRef || '-'}</dd>
            </div>
            <div>
              <dt>Invoice number</dt>
              <dd>{result.invoiceNumber || '-'}</dd>
            </div>
          </dl>
          <div className="button-row">
            <Link to={`/ticket/${bookingId}`} className="btn btn-primary">
              View Ticket
            </Link>
            <Link to="/my-bookings" className="btn btn-ghost">
              My Bookings
            </Link>
          </div>
        </div>
      </section>
    );
  }

  return (
    <section>
      <h1>Payment</h1>
      <form className="card payment-card" onSubmit={handlePay}>
        <h2>Booking summary</h2>
        <dl className="detail-list">
          {pnr && (
            <div>
              <dt>PNR</dt>
              <dd>{pnr}</dd>
            </div>
          )}
          <div>
            <dt>Booking ID</dt>
            <dd>{bookingId}</dd>
          </div>
          {seatNumbers?.length > 0 && (
            <div>
              <dt>Seats</dt>
              <dd>{seatNumbers.join(', ')}</dd>
            </div>
          )}
          <div>
            <dt>Amount payable</dt>
            <dd>
              <strong>{formatMoney(amount)}</strong>
            </dd>
          </div>
        </dl>

        <h2>Payment method</h2>
        {error && <p className="alert alert-error">{error}</p>}
        <div className="method-list">
          {METHODS.map((m) => (
            <label key={m.value} className={`method-option${method === m.value ? ' active' : ''}`}>
              <input
                type="radio"
                name="method"
                value={m.value}
                checked={method === m.value}
                onChange={() => setMethod(m.value)}
              />
              {m.label}
            </label>
          ))}
        </div>
        <button type="submit" className="btn btn-primary btn-block" disabled={submitting}>
          {submitting ? 'Processing…' : `Pay ${formatMoney(amount)}`}
        </button>
        <p className="muted small">This is a mock payment gateway for the capstone demo.</p>
      </form>
    </section>
  );
}
