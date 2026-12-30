// Small display helpers shared by pages.

// Backend times may arrive as "06:30:00" (LocalTime) or a full ISO datetime.
export function formatTime(value) {
  if (!value) return '-';
  const str = String(value);
  if (str.includes('T')) {
    const d = new Date(str);
    if (!Number.isNaN(d.getTime())) {
      return d.toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' });
    }
  }
  return str.slice(0, 5);
}

export function formatMoney(value) {
  const num = Number(value);
  if (Number.isNaN(num)) return '-';
  return `₹${num.toLocaleString('en-IN', { maximumFractionDigits: 2 })}`;
}

// AC_SLEEPER -> "AC Sleeper"
export function formatBusType(value) {
  if (!value) return '-';
  return String(value)
    .toLowerCase()
    .split('_')
    .map((w) => (w === 'ac' ? 'AC' : w.charAt(0).toUpperCase() + w.slice(1)))
    .join(' ');
}

export function todayIso() {
  const d = new Date();
  const pad = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}
