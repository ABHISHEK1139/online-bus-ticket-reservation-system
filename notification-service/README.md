# notification-service

Consumes booking lifecycle events from Kafka and stores them as
per-passenger notifications for the Online Bus Ticket Reservation System.

- **Port:** 8087
- **Database:** H2 file DB `./data/notification-service` by default; profile
  `mysql` uses MySQL `notification_db` (env `DB_USER` / `DB_PASSWORD`).
- **Depends on:** Kafka (env `KAFKA_BOOTSTRAP`, default `localhost:9092`,
  topic `booking-events`, consumer group `notification-service`). If the
  broker is down the service still starts and serves its REST endpoints;
  the consumer reconnects in the background.

## Endpoints

| Method | Path | Auth | Description |
|---|---|---|---|
| GET | `/api/notifications/my` | JWT | Current passenger's notifications, newest first |
| PUT | `/api/notifications/{id}/read` | JWT (owner/ADMIN) | Mark a notification as read |
| POST | `/internal/notifications` | `X-Internal-Key` header | Manual creation `{userId, email, type, message, bookingId, pnr}` (testing/admin) |

Consumed event JSON:
`{type: BOOKING_CREATED|BOOKING_CONFIRMED|BOOKING_CANCELLED, bookingId, pnr,
userId, email, message, timestamp}`.

Swagger UI: `http://localhost:8087/swagger-ui.html` ·
Health: `http://localhost:8087/actuator/health`

## Run

```bash
mvn -pl notification-service -am spring-boot:run
# MySQL profile:
mvn -pl notification-service -am spring-boot:run -Dspring-boot.run.profiles=mysql
```
