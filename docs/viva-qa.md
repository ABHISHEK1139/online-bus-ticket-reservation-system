# Viva / Demonstration Q&A — Online Bus Ticket Reservation System

Abhishek Kumar (2300033822), Batch 3, Faculty: M Jogendra Kumar

## Demo flow (5 minutes)
1. Open http://localhost:5173, search **Vijayawada → Hyderabad**, today's date.
2. Pick a bus → seat map shows booked seats greyed out → select 2 seats.
3. Login as demo@klu.in / demo123 (or register a new passenger).
4. Pay with UPI → transaction reference + invoice number shown.
5. My Bookings → View Ticket (PNR) → Print.
6. Login as admin@klu.in / admin123 → Admin panel: add a bus / route / schedule.
7. Show Eureka dashboard (8761) with all services registered, and one
   Swagger UI (e.g. booking-service 8085).

## Likely questions

**Why microservices instead of one Spring Boot app?**
Each business capability (auth, bus, route, booking, payment, notification)
is independently deployable and scalable, owns its database, and can fail
without taking down the whole system. Booking traffic spikes don't affect
search. This matches the case-study architecture requirement.

**How does authentication work?**
AuthService verifies email + BCrypt-hashed password and issues a JWT
(HS256, 24h expiry) containing userId, email, name and role. The React app
sends it as `Authorization: Bearer <token>`. The API Gateway validates the
signature on every request; each service also validates it statelessly with
Spring Security — no server-side sessions.

**How is role-based access enforced?**
Roles are PASSENGER and ADMIN, carried in the JWT. Spring Security rules:
bus/operator/route/schedule writes require ROLE_ADMIN; bookings, payments
and notifications are restricted to the owner (checked against the userId
in the token) or an admin. Public GET search needs no login.

**How do you prevent double-booking a seat?**
Two layers. First, BookingService loads all non-cancelled bookings for the
schedule and checks the requested seats against them; a conflict returns
HTTP 409, and seat numbers are validated against the bus capacity fetched
from RouteService. Second, because that check alone races under parallel
requests, booking and cancellation take a per-schedule ReentrantLock held
across check + insert + commit, so two simultaneous requests for the same
seat cannot both pass. Verified live on 30 Dec 2026: 8 parallel requests
for one seat → exactly 1 succeeded, 7 got 409 (docs/rigorous-e2e-test.py,
73/73 checks). A multi-instance deployment would replace the in-process
lock with a distributed lock or a database unique constraint.

**Where is Kafka used?**
On booking created/confirmed/cancelled, BookingService publishes a JSON
event to the `booking-events` topic. NotificationService consumes it and
stores a notification for the passenger. Publishing is asynchronous and
failure-tolerant, so booking still succeeds if Kafka is down — the event
path is decoupled from the transaction path.

**How do services find each other?**
Every service registers with the Eureka discovery server (8761). The
gateway routes `/api/**` paths to services; inter-service REST calls
(booking→route for seat map, payment→booking to confirm) use RestClient
with environment-configured base URLs.

**What databases?**
Database-per-service. Production profile uses MySQL 8 (one schema per
service: auth_db, booking_db, …) via Spring Data JPA/Hibernate. The default
dev profile uses H2 file databases so the project runs with zero setup;
switching is one flag: `--spring.profiles.active=mysql`.

**How is payment handled?**
PaymentService is a mock gateway: it validates the amount, records the
payment with a unique transaction reference and invoice number, then calls
BookingService's internal confirm endpoint (protected by an internal API
key header) to mark the booking CONFIRMED. A real gateway (Razorpay/Stripe)
would slot into the same place.

**How is the API documented and tested?**
springdoc-openapi generates Swagger UI per service from the controllers.
JUnit 5 + Mockito unit tests cover the service layer (seat conflicts,
duplicate email, schedule search, payment confirmation, Kafka event
handling); `mvn test` runs the whole suite.

**Frontend structure?**
React + Vite SPA with React Router: Search, Results, Seat Selection,
Payment, My Bookings, Ticket, Profile, Admin. Axios interceptor attaches
the JWT and redirects to login on 401. Admin routes are guarded by role.

**Exception handling?**
A shared `@RestControllerAdvice` in the common module returns a uniform
JSON error `{timestamp,status,error,message,path}` with correct codes:
400 validation, 401 unauthorized, 403 forbidden, 404 not found,
409 conflict (duplicate email, seat taken).

**What would you add next?**
Real payment gateway, email/SMS notifications, Redis seat-locking for
high concurrency, Docker/Kubernetes deployment of each service, and
centralised config (Spring Cloud Config).
