import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';

const base = 'http://127.0.0.1:8080/api';
let token;
async function request(path, body, expected) {
  const response = await fetch(base + path, {
    method: body ? 'POST' : 'GET',
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: 'Bearer ' + token } : {}),
    },
    body: JSON.stringify(body),
  });
  const data = await response.json();
  assert.ok(expected ? response.status === expected : response.ok,
    path + ' returned ' + response.status + ' ' + (data.message || ''));
  return data;
}

const credentials = { email: randomUUID() + '@example.com', password: randomUUID() };
await request('/auth/register', { ...credentials, name: 'Test Passenger' });
token = (await request('/auth/login', credentials)).token;
assert.ok(token);
if (process.argv.includes('--kafka')) {
  assert.equal((await request('/passengers/me')).email, credentials.email);
}
const date = new Date(Date.now() + 86400000).toLocaleDateString('sv-SE', { timeZone: 'Asia/Kolkata' });
const [bus] = await request('/schedules?source=Vijayawada&destination=Hyderabad&date=' + date);
assert.ok(bus?.totalSeats, 'Expected a seeded bus tomorrow');
const seats = () => request('/bookings/seats/' + bus.id);
const available = await seats();
const seat = Array.from({ length: bus.totalSeats }, (_, i) => i + 1)
  .find(n => !available.bookedSeats.includes(n));
assert.ok(seat);
const order = { scheduleId: bus.id, seatNumbers: [seat], passengerName: 'Test Passenger',
  passengerAge: 30, passengerGender: 'MALE' };
const booking = await request('/bookings', order, 201);
assert.equal(booking.status, 'PENDING_PAYMENT');
assert.ok((await seats()).bookedSeats.includes(seat));
await request('/bookings', order, 409);
const payment = { bookingId: booking.id, amount: bus.fare, method: 'UPI' };
await request('/payments', { ...payment, amount: bus.fare + 1 }, 400);
assert.equal((await request('/payments', payment, 201)).status, 'SUCCESS');
await request('/payments', payment, 409);
const ticket = await request('/bookings/' + booking.id);
assert.equal(ticket.status, 'CONFIRMED');
for (const key of ['source', 'destination', 'travelDate', 'busNumber', 'departureTime', 'arrivalTime']) {
  assert.equal(ticket[key], bus[key], key);
}
assert.ok((await request('/bookings/my')).some(b => b.pnr === ticket.pnr));
const cancel = '/bookings/' + booking.id + '/cancel';
const cancelled = await request(cancel, {});
assert.equal(cancelled.status, 'CANCELLED');
assert.equal(cancelled.refundStatus, 'REFUNDED');
assert.equal((await request('/payments/booking/' + booking.id))[0].status, 'REFUNDED');
assert.ok(!(await seats()).bookedSeats.includes(seat));
await request(cancel, {}, 409);
if (process.argv.includes('--kafka')) {
  const expected = ['BOOKING_CANCELLED', 'BOOKING_CONFIRMED', 'BOOKING_CREATED'];
  const deadline = Date.now() + 45000;
  let events;
  do {
    events = (await request('/notifications/my')).filter(n => n.pnr === ticket.pnr);
    if (events.length >= expected.length) break;
    await new Promise(resolve => setTimeout(resolve, 500));
  } while (Date.now() < deadline);
  assert.deepEqual(events.map(n => n.type).sort(), expected);
  assert.ok(events.every(n => n.bookingId === booking.id && n.email === credentials.email));
  console.log('PASS: Kafka notifications for', ticket.pnr);
}
console.log('PASS: registration, login, search, seat lock, payment, ticket, history, refund and seat release');
