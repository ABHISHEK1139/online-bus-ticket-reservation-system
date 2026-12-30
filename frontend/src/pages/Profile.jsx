import { useEffect, useState } from 'react';
import api, { errorMessage } from '../api/axios.js';

export default function Profile() {
  const [form, setForm] = useState({
    name: '',
    email: '',
    phone: '',
    age: '',
    gender: '',
    address: '',
  });
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  useEffect(() => {
    let cancelled = false;
    api
      .get('/api/passengers/me')
      .then((res) => {
        if (cancelled) return;
        const p = res.data || {};
        setForm({
          name: p.name || '',
          email: p.email || '',
          phone: p.phone || '',
          age: p.age ?? '',
          gender: p.gender || '',
          address: p.address || '',
        });
      })
      .catch((err) => {
        if (!cancelled) setError(errorMessage(err, 'Could not load your profile.'));
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, []);

  const update = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setNotice('');
    setSaving(true);
    try {
      const res = await api.put('/api/passengers/me', {
        name: form.name,
        phone: form.phone,
        age: form.age === '' ? null : Number(form.age),
        gender: form.gender || null,
        address: form.address,
      });
      const p = res.data || {};
      setForm((f) => ({
        ...f,
        name: p.name ?? f.name,
        phone: p.phone ?? f.phone,
        age: p.age ?? f.age,
        gender: p.gender ?? f.gender,
        address: p.address ?? f.address,
      }));
      // Keep the navbar name in sync.
      try {
        const stored = JSON.parse(localStorage.getItem('user') || 'null');
        if (stored && p.name) {
          stored.name = p.name;
          localStorage.setItem('user', JSON.stringify(stored));
        }
      } catch {
        /* ignore */
      }
      setNotice('Profile updated.');
    } catch (err) {
      setError(errorMessage(err, 'Could not save your profile.'));
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <p className="muted">Loading profile…</p>;

  return (
    <section>
      <h1>My Profile</h1>
      <form className="card profile-card" onSubmit={handleSubmit}>
        {error && <p className="alert alert-error">{error}</p>}
        {notice && <p className="alert alert-success">{notice}</p>}
        <label className="field">
          <span>Full name</span>
          <input value={form.name} onChange={update('name')} required />
        </label>
        {form.email && (
          <label className="field">
            <span>Email</span>
            <input value={form.email} disabled />
          </label>
        )}
        <label className="field">
          <span>Phone</span>
          <input type="tel" value={form.phone} onChange={update('phone')} />
        </label>
        <div className="form-row">
          <label className="field">
            <span>Age</span>
            <input type="number" min="1" max="120" value={form.age} onChange={update('age')} />
          </label>
          <label className="field">
            <span>Gender</span>
            <select value={form.gender} onChange={update('gender')}>
              <option value="">Select</option>
              <option value="MALE">Male</option>
              <option value="FEMALE">Female</option>
              <option value="OTHER">Other</option>
            </select>
          </label>
        </div>
        <label className="field">
          <span>Address</span>
          <textarea rows="3" value={form.address} onChange={update('address')} />
        </label>
        <button type="submit" className="btn btn-primary" disabled={saving}>
          {saving ? 'Saving…' : 'Save Profile'}
        </button>
      </form>
    </section>
  );
}
