#!/usr/bin/env python3
"""Rigorous adversarial E2E tests for the bus reservation system.
Each check prints PASS/FAIL with expected vs actual. Exit 1 on any FAIL."""
import concurrent.futures
import datetime
import json
import sys
import urllib.error
import urllib.request

GW = 'http://127.0.0.1:8080'
results = []


def call(method, path, body=None, token=None, base=GW, headers=None):
    h = {'Content-Type': 'application/json'}
    if token:
        h['Authorization'] = 'Bearer ' + token
    if headers:
        h.update(headers)
    req = urllib.request.Request(base + path, method=method,
                                 data=json.dumps(body).encode() if body is not None else None,
                                 headers=h)
    try:
        with urllib.request.urlopen(req, timeout=30) as r:
            raw = r.read()
            return r.status, json.loads(raw) if raw else {}
    except urllib.error.HTTPError as e:
        raw = e.read()
        try:
            return e.code, json.loads(raw) if raw else {}
        except Exception:
            return e.code, {'raw': raw.decode(errors='replace')[:200]}


def check(name, actual, expected):
    ok = actual == expected
    results.append((name, ok, expected, actual))
    print(('PASS' if ok else 'FAIL'), name, '| expected', expected, '| got', actual)


today = datetime.date.today().isoformat()
tomorrow = (datetime.date.today() + datetime.timedelta(days=1)).isoformat()

# ---------- Auth ----------
s, r = call('POST', '/api/auth/register',
            {'name': 'Test User', 'email': 'test1@klu.in', 'password': 'secret123', 'phone': '9876543210'})
check('register new user', s, 201)
tok1 = r.get('token')
check('register returns PASSENGER role', r.get('role'), 'PASSENGER')

s, r = call('POST', '/api/auth/register',
            {'name': 'Dup', 'email': 'test1@klu.in', 'password': 'secret123', 'phone': '9876543210'})
check('register duplicate email -> 409', s, 409)

s, r = call('POST', '/api/auth/register',
            {'name': 'Bad', 'email': 'not-an-email', 'password': 'secret123', 'phone': '9876543210'})
check('register invalid email -> 400', s, 400)

s, r = call('POST', '/api/auth/register',
            {'name': 'Short', 'email': 'short@klu.in', 'password': '123', 'phone': '9876543210'})
check('register short password -> 400', s, 400)

s, r = call('POST', '/api/auth/register', {'name': '', 'email': '', 'password': '', 'phone': ''})
check('register empty fields -> 400', s, 400)

s, r = call('POST', '/api/auth/login', {'email': 'test1@klu.in', 'password': 'wrongpass'})
check('login wrong password -> 401', s, 401)

s, r = call('POST', '/api/auth/login', {'email': 'ghost@klu.in', 'password': 'secret123'})
check('login unknown email -> 401', s, 401)

s, r = call('POST', '/api/auth/login', {'email': 'TEST1@KLU.IN', 'password': 'secret123'})
check('login email case-insensitive', s, 200)

s, r = call('GET', '/api/auth/me', token=tok1)
check('me with token', (s, r.get('email')), (200, 'test1@klu.in'))

s, r = call('GET', '/api/auth/me', token=tok1 + 'tamper')
check('tampered JWT -> 401', s, 401)

s, r = call('GET', '/api/auth/me')
check('me without token -> 401', s, 401)

# second user for ownership tests
s, r2 = call('POST', '/api/auth/register',
             {'name': 'Other User', 'email': 'test2@klu.in', 'password': 'secret123', 'phone': '9876543211'})
tok2 = r2.get('token')

s, admin = call('POST', '/api/auth/login', {'email': 'admin@klu.in', 'password': 'admin123'})
atok = admin.get('token')
check('admin login role', admin.get('role'), 'ADMIN')

# ---------- Search ----------
s, schs = call('GET', f'/api/schedules?source=Vijayawada&destination=Hyderabad&date={today}')
check('search Vijayawada-Hyderabad today', (s, len(schs) >= 1), (200, True))
sch = schs[0]

s, schs2 = call('GET', f'/api/schedules?source=vijayawada&destination=hyderabad&date={today}')
check('search case-insensitive', (s, len(schs2) == len(schs)), (200, True))

s, none = call('GET', f'/api/schedules?source=Nowhere&destination=Hyderabad&date={today}')
check('search unknown city -> empty', (s, none), (200, []))

s, past = call('GET', '/api/schedules?source=Vijayawada&destination=Hyderabad&date=2020-01-01')
check('search past date -> empty', (s, past), (200, []))

s, bad = call('GET', '/api/schedules?source=Vijayawada&destination=Hyderabad&date=30-12-2026')
check('search malformed date -> 400', s, 400)

s, one = call('GET', f"/api/schedules/{sch['id']}")
check('schedule by id enriched', (s, one.get('busNumber') is not None), (200, True))

s, _ = call('GET', '/api/schedules/999999')
check('schedule missing id -> 404', s, 404)

# ---------- RBAC ----------
for name, method, path, body in [
    ('passenger create bus', 'POST', '/api/buses',
     {'operatorId': 1, 'busNumber': 'ZZ99ZZ9999', 'busType': 'VOLVO', 'totalSeats': 30, 'amenities': 'AC'}),
    ('passenger create operator', 'POST', '/api/operators',
     {'name': 'X', 'contactEmail': 'x@x.in', 'phone': '1234567890'}),
    ('passenger create route', 'POST', '/api/routes',
     {'source': 'A', 'destination': 'B', 'distanceKm': 10}),
    ('passenger create schedule', 'POST', '/api/schedules',
     {'routeId': 1, 'busId': 1, 'travelDate': tomorrow, 'departureTime': '06:00:00',
      'arrivalTime': '11:00:00', 'fare': 500}),
    ('passenger list all passengers', 'GET', '/api/passengers', None),
    ('passenger delete bus', 'DELETE', '/api/buses/1', None),
]:
    s, _ = call(method, path, body, token=tok1)
    check(name + ' -> 403', s, 403)

s, _ = call('POST', '/api/buses',
            {'operatorId': 9999, 'busNumber': 'ZZ99ZZ9998', 'busType': 'VOLVO', 'totalSeats': 30, 'amenities': 'AC'},
            token=atok)
check('admin create bus unknown operator -> 400', s, 400)

s, buses = call('GET', '/api/buses')
check('public list buses', (s, len(buses) >= 4), (200, True))
dup_number = buses[0]['busNumber']
s, _ = call('POST', '/api/buses',
            {'operatorId': 1, 'busNumber': dup_number, 'busType': 'VOLVO', 'totalSeats': 30, 'amenities': 'AC'},
            token=atok)
check('admin create bus duplicate number -> 409', s, 409)

# ---------- Booking validation ----------
def book(tok, seats, schedule_id=None):
    return call('POST', '/api/bookings',
                {'scheduleId': schedule_id or sch['id'], 'seatNumbers': seats,
                 'passengerName': 'Test User', 'passengerAge': 21, 'passengerGender': 'MALE'},
                token=tok)

s, _ = book(tok1, [0])
check('book seat 0 -> 400', s, 400)
s, _ = book(tok1, [-3])
check('book negative seat -> 400', s, 400)
s, _ = book(tok1, [sch['totalSeats'] + 1])
check('book seat beyond capacity -> 400', s, 400)
s, _ = book(tok1, [7, 7])
check('book duplicate seats in request -> 400', s, 400)
s, _ = book(tok1, [])
check('book empty seats -> 400', s, 400)
s, _ = book(tok1, [8], schedule_id=999999)
check('book unknown schedule -> 404', s, 404)
s, _ = call('POST', '/api/bookings',
            {'scheduleId': sch['id'], 'seatNumbers': [8], 'passengerName': '',
             'passengerAge': 21, 'passengerGender': 'MALE'}, token=tok1)
check('book blank passenger name -> 400', s, 400)
s, _ = call('POST', '/api/bookings',
            {'scheduleId': sch['id'], 'seatNumbers': [8], 'passengerName': 'T',
             'passengerAge': 0, 'passengerGender': 'MALE'}, token=tok1)
check('book age 0 -> 400', s, 400)
s, _ = call('POST', '/api/bookings',
            {'scheduleId': sch['id'], 'seatNumbers': [8], 'passengerName': 'T',
             'passengerAge': 21, 'passengerGender': 'X'}, token=tok1)
check('book invalid gender -> 400', s, 400)

s, booking = book(tok1, [10, 11])
check('book seats 10,11', (s, booking.get('status')), (201, 'PENDING_PAYMENT'))
check('fare = 2 x schedule fare', booking.get('totalFare'), sch['fare'] * 2)
check('PNR length 8', len(booking.get('pnr', '')), 8)
bid = booking['id']

s, _ = book(tok2, [10])
check('other user same seat -> 409', s, 409)

s, seatmap = call('GET', f"/api/bookings/seats/{sch['id']}", token=tok1)
check('seat map shows booked', sorted(seatmap.get('bookedSeats', [])), [10, 11])

# ownership
s, _ = call('GET', f'/api/bookings/{bid}', token=tok2)
check("other user reads booking -> 403", s, 403)
s, _ = call('POST', f'/api/bookings/{bid}/cancel', {}, token=tok2)
check("other user cancels booking -> 403", s, 403)
s, r = call('GET', f'/api/bookings/{bid}', token=atok)
check('admin reads any booking', s, 200)

# ---------- Payment ----------
s, _ = call('POST', '/api/payments', {'bookingId': bid, 'amount': -5, 'method': 'UPI'}, token=tok1)
check('pay negative amount -> 400', s, 400)
s, _ = call('POST', '/api/payments', {'bookingId': bid, 'amount': 0, 'method': 'UPI'}, token=tok1)
check('pay zero amount -> 400', s, 400)
s, _ = call('POST', '/api/payments', {'bookingId': bid, 'amount': 100, 'method': 'CASH'}, token=tok1)
check('pay invalid method -> 400', s, 400)

s, pay = call('POST', '/api/payments',
              {'bookingId': bid, 'amount': booking['totalFare'], 'method': 'UPI'}, token=tok1)
check('pay success', (s, pay.get('status')), (201, 'SUCCESS'))
check('invoice number present', str(pay.get('invoiceNumber', '')).startswith('INV-'), True)

s, after = call('GET', f'/api/bookings/{bid}', token=tok1)
check('booking CONFIRMED after payment', after.get('status'), 'CONFIRMED')

# double payment on confirmed booking
s, pay2 = call('POST', '/api/payments',
               {'bookingId': bid, 'amount': booking['totalFare'], 'method': 'CARD'}, token=tok1)
check('double payment -> 409', s, 409)

# amount tampering on a fresh booking
s, b_amt = book(tok1, [13])
s, _ = call('POST', '/api/payments',
            {'bookingId': b_amt['id'], 'amount': 1, 'method': 'UPI'}, token=tok1)
check('pay wrong amount -> 400', s, 400)
s, _ = call('POST', '/api/payments',
            {'bookingId': b_amt['id'], 'amount': b_amt['totalFare'], 'method': 'UPI'}, token=tok2)
check("pay other user's booking -> 403", s, 403)
s, _ = call('POST', '/api/payments',
            {'bookingId': 999999, 'amount': 100, 'method': 'UPI'}, token=tok1)
check('pay unknown booking -> 404', s, 404)

# ---------- Cancel flow ----------
s, b2 = book(tok1, [12])
s, c = call('POST', f"/api/bookings/{b2['id']}/cancel", {}, token=tok1)
check('cancel pending booking', (s, c.get('status')), (200, 'CANCELLED'))
s, _ = call('POST', f"/api/bookings/{b2['id']}/cancel", {}, token=tok1)
check('cancel already-cancelled -> 409', s, 409)
s, b3 = book(tok2, [12])
check('seat freed after cancel, rebook ok', s, 201)

# pay for cancelled booking
s, pay3 = call('POST', '/api/payments',
               {'bookingId': b2['id'], 'amount': b2['totalFare'], 'method': 'UPI'}, token=tok1)
check('pay for cancelled booking -> 409', s, 409)

# ---------- Internal endpoint protection (direct port) ----------
s, _ = call('POST', f'/internal/bookings/{b3["id"]}/confirm', {}, base='http://127.0.0.1:8085')
check('internal confirm no key -> 403', s, 403)
s, _ = call('POST', f'/internal/bookings/{b3["id"]}/confirm', {}, base='http://127.0.0.1:8085',
            headers={'X-Internal-Key': 'wrong-key'})
check('internal confirm wrong key -> 403', s, 403)
s, r = call('POST', f'/internal/bookings/{b3["id"]}/confirm', {}, base='http://127.0.0.1:8085',
            headers={'X-Internal-Key': 'dev-internal-key'})
check('internal confirm correct key', (s, r.get('status')), (200, 'CONFIRMED'))

# internal path must not be reachable via gateway
s, _ = call('POST', f'/internal/bookings/{b3["id"]}/confirm', {}, token=atok,
            headers={'X-Internal-Key': 'dev-internal-key'})
check('internal via gateway -> 404', s, 404)

# ---------- Passenger profile ----------
s, prof = call('GET', '/api/passengers/me', token=tok1)
check('profile auto-created', (s, prof.get('email')), (200, 'test1@klu.in'))
s, prof = call('PUT', '/api/passengers/me',
               {'name': 'Test User', 'phone': '9876543210', 'age': 21,
                'gender': 'MALE', 'address': 'Vijayawada'}, token=tok1)
check('profile update', (s, prof.get('address')), (200, 'Vijayawada'))
s, _ = call('PUT', '/api/passengers/me',
            {'name': 'Test User', 'phone': 'abc', 'age': 21, 'gender': 'MALE', 'address': 'X'},
            token=tok1)
check('profile invalid phone -> 400', s, 400)

# ---------- Concurrency: 8 parallel bookings for same seat ----------
s, schs_t = call('GET', f'/api/schedules?source=Vijayawada&destination=Chennai&date={tomorrow}')
target = schs_t[0]
def race(_):
    return book(tok1, [20], schedule_id=target['id'])[0]
with concurrent.futures.ThreadPoolExecutor(max_workers=8) as ex:
    codes = list(ex.map(race, range(8)))
check('concurrent same-seat: exactly one 201', codes.count(201), 1)
print('INFO concurrent codes', sorted(codes))

# ---------- Gateway / misc ----------
s, _ = call('GET', '/api/bookings/my')
check('protected without token -> 401', s, 401)
s, _ = call('GET', '/api/unknown-thing', token=tok1)
check('unknown route -> 404', s, 404)
s, notes = call('GET', '/api/notifications/my', token=tok1)
check('notifications list ok', s, 200)
s, _ = call('POST', '/internal/notifications',
            {'userId': 1, 'email': 'a@b.in', 'type': 'TEST', 'message': 'hi'},
            base='http://127.0.0.1:8087')
check('internal notification no key -> 403', s, 403)

# CORS preflight
req = urllib.request.Request(GW + '/api/schedules', method='OPTIONS', headers={
    'Origin': 'http://localhost:5173',
    'Access-Control-Request-Method': 'GET',
    'Access-Control-Request-Headers': 'authorization'})
try:
    with urllib.request.urlopen(req, timeout=15) as r:
        cors_ok = r.headers.get('Access-Control-Allow-Origin') is not None
        check('CORS preflight', (r.status in (200, 204), cors_ok), (True, True))
except urllib.error.HTTPError as e:
    check('CORS preflight', e.code, 200)

failed = [r for r in results if not r[1]]
print(f'\n{len(results) - len(failed)}/{len(results)} checks passed')
if failed:
    print('FAILED:', [f[0] for f in failed])
    sys.exit(1)
