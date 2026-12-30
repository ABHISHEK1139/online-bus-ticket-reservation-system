# payment-service

Mock payment gateway for the Online Bus Ticket Reservation System. Every
payment with a positive amount succeeds; on success the service calls
booking-service's internal confirm endpoint so the ticket becomes
`CONFIRMED`.

- **Port:** 8086
- **Database:** H2 file DB `./data/payment-service` by default; profile
  `mysql` uses MySQL `payment_db` (env `DB_USER` / `DB_PASSWORD`).
- **Depends on:** booking-service (env `BOOKING_SERVICE_URL`, default
  `http://localhost:8085`; internal key env `INTERNAL_KEY`). If the confirm
  callback fails, the payment still succeeds and a warning is logged.

## Endpoints

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/api/payments` | JWT | Pay `{bookingId, amount, method: UPI\|CARD\|NETBANKING}` → 201 `{id, bookingId, amount, status: SUCCESS, transactionRef, invoiceNumber}` |
| GET | `/api/payments/my` | JWT | Current passenger's payments |
| GET | `/api/payments/booking/{bookingId}` | JWT (owner/ADMIN) | Payments for one booking |

`transactionRef` is `TXN-<uuid>`; `invoiceNumber` is `INV-yyyyMMdd-<id>`.

Swagger UI: `http://localhost:8086/swagger-ui.html` ·
Health: `http://localhost:8086/actuator/health`

## Run

```bash
mvn -pl payment-service -am spring-boot:run
# MySQL profile:
mvn -pl payment-service -am spring-boot:run -Dspring-boot.run.profiles=mysql
```
