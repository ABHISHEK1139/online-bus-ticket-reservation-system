import { useCallback, useEffect, useState } from 'react';
import api, { errorMessage } from '../api/axios.js';
import { formatBusType, formatMoney, formatTime, todayIso } from '../utils/format.js';

const TABS = ['Buses', 'Operators', 'Routes', 'Schedules'];
const BUS_TYPES = ['AC_SEATER', 'AC_SLEEPER', 'NON_AC_SEATER', 'VOLVO'];

export default function Admin() {
  const [tab, setTab] = useState('Buses');
  const [buses, setBuses] = useState([]);
  const [operators, setOperators] = useState([]);
  const [routes, setRoutes] = useState([]);
  const [schedules, setSchedules] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const loadAll = useCallback(async () => {
    setLoading(true);
    try {
      const [b, o, r, s] = await Promise.all([
        api.get('/api/buses'),
        api.get('/api/operators'),
        api.get('/api/routes'),
        api.get('/api/schedules'),
      ]);
      setBuses(Array.isArray(b.data) ? b.data : []);
      setOperators(Array.isArray(o.data) ? o.data : []);
      setRoutes(Array.isArray(r.data) ? r.data : []);
      setSchedules(Array.isArray(s.data) ? s.data : []);
      setError('');
    } catch (err) {
      setError(errorMessage(err, 'Could not load admin data.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  // Shared create/delete helpers: run the call, show feedback, refresh lists.
  const run = async (action, successText) => {
    setError('');
    setNotice('');
    try {
      await action();
      setNotice(successText);
      await loadAll();
      return true;
    } catch (err) {
      setError(errorMessage(err));
      return false;
    }
  };

  const remove = (path, label) => {
    if (!window.confirm(`Delete this ${label}?`)) return;
    run(() => api.delete(path), `${label} deleted.`);
  };

  const operatorName = (id) => operators.find((o) => o.id === id)?.name || `#${id}`;
  const routeLabel = (id) => {
    const r = routes.find((x) => x.id === id);
    return r ? `${r.source} → ${r.destination}` : `#${id}`;
  };
  const busLabel = (id) => buses.find((b) => b.id === id)?.busNumber || `#${id}`;

  return (
    <section>
      <h1>Admin Panel</h1>
      <p className="muted">Manage buses, operators, routes and schedules.</p>

      <div className="tabs">
        {TABS.map((t) => (
          <button
            key={t}
            type="button"
            className={`tab${tab === t ? ' active' : ''}`}
            onClick={() => setTab(t)}
          >
            {t}
          </button>
        ))}
      </div>

      {error && <p className="alert alert-error">{error}</p>}
      {notice && <p className="alert alert-success">{notice}</p>}
      {loading && <p className="muted">Loading…</p>}

      {!loading && tab === 'Buses' && (
        <>
          <BusForm operators={operators} run={run} />
          <div className="card table-card">
            <table className="table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Bus Number</th>
                  <th>Type</th>
                  <th>Operator</th>
                  <th>Seats</th>
                  <th>Amenities</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {buses.map((b) => (
                  <tr key={b.id}>
                    <td>{b.id}</td>
                    <td>
                      <strong>{b.busNumber}</strong>
                    </td>
                    <td>{formatBusType(b.busType)}</td>
                    <td>{operatorName(b.operatorId)}</td>
                    <td>{b.totalSeats}</td>
                    <td>{b.amenities || '-'}</td>
                    <td>
                      <button
                        type="button"
                        className="btn btn-small btn-danger"
                        onClick={() => remove(`/api/buses/${b.id}`, 'bus')}
                      >
                        Delete
                      </button>
                    </td>
                  </tr>
                ))}
                {buses.length === 0 && (
                  <tr>
                    <td colSpan="7" className="muted">
                      No buses yet.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </>
      )}

      {!loading && tab === 'Operators' && (
        <>
          <OperatorForm run={run} />
          <div className="card table-card">
            <table className="table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Name</th>
                  <th>Email</th>
                  <th>Phone</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {operators.map((o) => (
                  <tr key={o.id}>
                    <td>{o.id}</td>
                    <td>
                      <strong>{o.name}</strong>
                    </td>
                    <td>{o.email || o.contactEmail || '-'}</td>
                    <td>{o.phone || o.contactPhone || '-'}</td>
                    <td>
                      <button
                        type="button"
                        className="btn btn-small btn-danger"
                        onClick={() => remove(`/api/operators/${o.id}`, 'operator')}
                      >
                        Delete
                      </button>
                    </td>
                  </tr>
                ))}
                {operators.length === 0 && (
                  <tr>
                    <td colSpan="5" className="muted">
                      No operators yet.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </>
      )}

      {!loading && tab === 'Routes' && (
        <>
          <RouteForm run={run} />
          <div className="card table-card">
            <table className="table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Source</th>
                  <th>Destination</th>
                  <th>Distance (km)</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {routes.map((r) => (
                  <tr key={r.id}>
                    <td>{r.id}</td>
                    <td>{r.source}</td>
                    <td>{r.destination}</td>
                    <td>{r.distanceKm}</td>
                    <td>
                      <button
                        type="button"
                        className="btn btn-small btn-danger"
                        onClick={() => remove(`/api/routes/${r.id}`, 'route')}
                      >
                        Delete
                      </button>
                    </td>
                  </tr>
                ))}
                {routes.length === 0 && (
                  <tr>
                    <td colSpan="5" className="muted">
                      No routes yet.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </>
      )}

      {!loading && tab === 'Schedules' && (
        <>
          <ScheduleForm routes={routes} buses={buses} routeLabel={routeLabel} run={run} />
          <div className="card table-card">
            <table className="table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Route</th>
                  <th>Bus</th>
                  <th>Date</th>
                  <th>Departure</th>
                  <th>Arrival</th>
                  <th>Fare</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {schedules.map((s) => (
                  <tr key={s.id}>
                    <td>{s.id}</td>
                    <td>
                      {s.source && s.destination
                        ? `${s.source} → ${s.destination}`
                        : routeLabel(s.routeId)}
                    </td>
                    <td>{s.busNumber || busLabel(s.busId)}</td>
                    <td>{s.travelDate}</td>
                    <td>{formatTime(s.departureTime)}</td>
                    <td>{formatTime(s.arrivalTime)}</td>
                    <td>{formatMoney(s.fare)}</td>
                    <td>
                      <button
                        type="button"
                        className="btn btn-small btn-danger"
                        onClick={() => remove(`/api/schedules/${s.id}`, 'schedule')}
                      >
                        Delete
                      </button>
                    </td>
                  </tr>
                ))}
                {schedules.length === 0 && (
                  <tr>
                    <td colSpan="8" className="muted">
                      No schedules yet.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </>
      )}
    </section>
  );
}

function BusForm({ operators, run }) {
  const [form, setForm] = useState({
    operatorId: '',
    busNumber: '',
    busType: 'AC_SEATER',
    totalSeats: 40,
    amenities: '',
  });
  const update = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  const submit = async (e) => {
    e.preventDefault();
    const ok = await run(
      () =>
        api.post('/api/buses', {
          operatorId: Number(form.operatorId),
          busNumber: form.busNumber,
          busType: form.busType,
          totalSeats: Number(form.totalSeats),
          amenities: form.amenities,
        }),
      'Bus created.'
    );
    if (ok) setForm({ operatorId: '', busNumber: '', busType: 'AC_SEATER', totalSeats: 40, amenities: '' });
  };

  return (
    <form className="card admin-form" onSubmit={submit}>
      <h2>Add bus</h2>
      <div className="form-grid">
        <label className="field">
          <span>Operator</span>
          <select value={form.operatorId} onChange={update('operatorId')} required>
            <option value="">Select operator</option>
            {operators.map((o) => (
              <option key={o.id} value={o.id}>
                {o.name}
              </option>
            ))}
          </select>
        </label>
        <label className="field">
          <span>Bus number</span>
          <input value={form.busNumber} onChange={update('busNumber')} placeholder="AP39Z1234" required />
        </label>
        <label className="field">
          <span>Bus type</span>
          <select value={form.busType} onChange={update('busType')}>
            {BUS_TYPES.map((t) => (
              <option key={t} value={t}>
                {formatBusType(t)}
              </option>
            ))}
          </select>
        </label>
        <label className="field">
          <span>Total seats</span>
          <input type="number" min="1" max="100" value={form.totalSeats} onChange={update('totalSeats')} required />
        </label>
        <label className="field">
          <span>Amenities</span>
          <input value={form.amenities} onChange={update('amenities')} placeholder="WiFi, Charging point" />
        </label>
      </div>
      <button type="submit" className="btn btn-primary">
        Add Bus
      </button>
    </form>
  );
}

function OperatorForm({ run }) {
  const [form, setForm] = useState({ name: '', contactEmail: '', phone: '' });
  const update = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  const submit = async (e) => {
    e.preventDefault();
    const ok = await run(() => api.post('/api/operators', form), 'Operator created.');
    if (ok) setForm({ name: '', contactEmail: '', phone: '' });
  };

  return (
    <form className="card admin-form" onSubmit={submit}>
      <h2>Add operator</h2>
      <div className="form-grid">
        <label className="field">
          <span>Name</span>
          <input value={form.name} onChange={update('name')} placeholder="APSRTC" required />
        </label>
        <label className="field">
          <span>Email</span>
          <input type="email" value={form.contactEmail} onChange={update('contactEmail')} placeholder="ops@example.com" />
        </label>
        <label className="field">
          <span>Phone</span>
          <input type="tel" value={form.phone} onChange={update('phone')} placeholder="9876543210" />
        </label>
      </div>
      <button type="submit" className="btn btn-primary">
        Add Operator
      </button>
    </form>
  );
}

function RouteForm({ run }) {
  const [form, setForm] = useState({ source: '', destination: '', distanceKm: '' });
  const update = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  const submit = async (e) => {
    e.preventDefault();
    const ok = await run(
      () =>
        api.post('/api/routes', {
          source: form.source,
          destination: form.destination,
          distanceKm: Number(form.distanceKm),
        }),
      'Route created.'
    );
    if (ok) setForm({ source: '', destination: '', distanceKm: '' });
  };

  return (
    <form className="card admin-form" onSubmit={submit}>
      <h2>Add route</h2>
      <div className="form-grid">
        <label className="field">
          <span>Source</span>
          <input value={form.source} onChange={update('source')} placeholder="Vijayawada" required />
        </label>
        <label className="field">
          <span>Destination</span>
          <input value={form.destination} onChange={update('destination')} placeholder="Hyderabad" required />
        </label>
        <label className="field">
          <span>Distance (km)</span>
          <input type="number" min="1" value={form.distanceKm} onChange={update('distanceKm')} required />
        </label>
      </div>
      <button type="submit" className="btn btn-primary">
        Add Route
      </button>
    </form>
  );
}

function ScheduleForm({ routes, buses, routeLabel, run }) {
  const [form, setForm] = useState({
    routeId: '',
    busId: '',
    travelDate: todayIso(),
    departureTime: '06:00',
    arrivalTime: '12:00',
    fare: '',
  });
  const update = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  const submit = async (e) => {
    e.preventDefault();
    const ok = await run(
      () =>
        api.post('/api/schedules', {
          routeId: Number(form.routeId),
          busId: Number(form.busId),
          travelDate: form.travelDate,
          departureTime: `${form.departureTime}:00`,
          arrivalTime: `${form.arrivalTime}:00`,
          fare: Number(form.fare),
        }),
      'Schedule created.'
    );
    if (ok) {
      setForm({
        routeId: '',
        busId: '',
        travelDate: todayIso(),
        departureTime: '06:00',
        arrivalTime: '12:00',
        fare: '',
      });
    }
  };

  return (
    <form className="card admin-form" onSubmit={submit}>
      <h2>Add schedule</h2>
      <div className="form-grid">
        <label className="field">
          <span>Route</span>
          <select value={form.routeId} onChange={update('routeId')} required>
            <option value="">Select route</option>
            {routes.map((r) => (
              <option key={r.id} value={r.id}>
                {routeLabel(r.id)}
              </option>
            ))}
          </select>
        </label>
        <label className="field">
          <span>Bus</span>
          <select value={form.busId} onChange={update('busId')} required>
            <option value="">Select bus</option>
            {buses.map((b) => (
              <option key={b.id} value={b.id}>
                {b.busNumber} ({formatBusType(b.busType)})
              </option>
            ))}
          </select>
        </label>
        <label className="field">
          <span>Travel date</span>
          <input type="date" value={form.travelDate} onChange={update('travelDate')} required />
        </label>
        <label className="field">
          <span>Departure time</span>
          <input type="time" value={form.departureTime} onChange={update('departureTime')} required />
        </label>
        <label className="field">
          <span>Arrival time</span>
          <input type="time" value={form.arrivalTime} onChange={update('arrivalTime')} required />
        </label>
        <label className="field">
          <span>Fare (₹)</span>
          <input type="number" min="1" step="0.01" value={form.fare} onChange={update('fare')} required />
        </label>
      </div>
      <button type="submit" className="btn btn-primary">
        Add Schedule
      </button>
    </form>
  );
}
