# booking-service

Seat map, ticket booking and cancellation for the Online Bus Ticket
Reservation System. Publishes booking lifecycle events to Kafka.

- **Port:** 8085
- **Database:** H2 file DB `./data/booking-service` by default; profile
  `mysql` uses MySQL `booking_db` (env `DB_USER` / `DB_PASSWORD`).
- **Depends on:** route-service (schedule lookup, env `ROUTE_SERVICE_URL`,
  default `http://localhost:8084`), Kafka (env `KAFKA_BOOTSTRAP`, default
  `localhost:9092` — publishing is async and failure-tolerant, so bookings
  work with no broker).

## Endpoints

| Method | Path | Auth | Description |
|---|---|---|---|
| GET | `/api/bookings/seats/{scheduleId}` | JWT | `{scheduleId, totalSeats, bookedSeats, fare}` |
| POST | `/api/bookings` | JWT | Create booking `{scheduleId, seatNumbers, passengerName, passengerAge, passengerGender}` → 201, status `PENDING_PAYMENT`, 8-char PNR. Seat already booked → 409 |
| GET | `/api/bookings/my` | JWT | Current passenger's bookings |
| GET | `/api/bookings/{id}` | JWT (owner/ADMIN) | One booking |
| POST | `/api/bookings/{id}/cancel` | JWT (owner/ADMIN) | Cancel booking |
| POST | `/internal/bookings/{id}/confirm` | `X-Internal-Key` header | Called by payment-service after payment; sets `CONFIRMED` |

Kafka topic `booking-events`: JSON
`{type: BOOKING_CREATED|BOOKING_CONFIRMED|BOOKING_CANCELLED, bookingId, pnr,
userId, email, message, timestamp}`.

Swagger UI: `http://localhost:8085/swagger-ui.html` ·
Health: `http://localhost:8085/actuator/health`

## Run

```bash
mvn -pl booking-service -am spring-boot:run
# MySQL profile:
mvn -pl booking-service -am spring-boot:run -Dspring-boot.run.profiles=mysql
```
