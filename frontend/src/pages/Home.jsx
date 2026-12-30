import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { todayIso } from '../utils/format.js';

const CITIES = ['Vijayawada', 'Hyderabad', 'Chennai', 'Bangalore', 'Visakhapatnam'];

export default function Home() {
  const navigate = useNavigate();
  const [source, setSource] = useState('Vijayawada');
  const [destination, setDestination] = useState('Hyderabad');
  const [date, setDate] = useState(todayIso());
  const [error, setError] = useState('');

  const handleSearch = (e) => {
    e.preventDefault();
    if (!source.trim() || !destination.trim() || !date) {
      setError('Please enter source, destination and travel date.');
      return;
    }
    if (source.trim().toLowerCase() === destination.trim().toLowerCase()) {
      setError('Source and destination cannot be the same.');
      return;
    }
    const params = new URLSearchParams({
      source: source.trim(),
      destination: destination.trim(),
      date,
    });
    navigate(`/results?${params.toString()}`);
  };

  const swap = () => {
    setSource(destination);
    setDestination(source);
  };

  return (
    <section className="hero">
      <h1>Book your bus ticket</h1>
      <p className="muted">Search buses, pick your seats, pay online and download your e-ticket.</p>

      <form className="card search-card" onSubmit={handleSearch}>
        <div className="search-grid">
          <label className="field">
            <span>From</span>
            <input
              list="cities"
              value={source}
              onChange={(e) => setSource(e.target.value)}
              placeholder="Source city"
              required
            />
          </label>
          <button type="button" className="btn btn-ghost swap-btn" onClick={swap} title="Swap">
            ⇄
          </button>
          <label className="field">
            <span>To</span>
            <input
              list="cities"
              value={destination}
              onChange={(e) => setDestination(e.target.value)}
              placeholder="Destination city"
              required
            />
          </label>
          <label className="field">
            <span>Date of journey</span>
            <input
              type="date"
              value={date}
              min={todayIso()}
              onChange={(e) => setDate(e.target.value)}
              required
            />
          </label>
          <button type="submit" className="btn btn-primary search-btn">
            Search Buses
          </button>
        </div>
        <datalist id="cities">
          {CITIES.map((city) => (
            <option key={city} value={city} />
          ))}
        </datalist>
        {error && <p className="alert alert-error">{error}</p>}
      </form>

      <div className="card">
        <h2>Popular routes</h2>
        <ul className="route-list">
          <li>Vijayawada → Hyderabad</li>
          <li>Vijayawada → Chennai</li>
          <li>Hyderabad → Bangalore</li>
          <li>Vijayawada → Visakhapatnam</li>
        </ul>
      </div>
    </section>
  );
}
