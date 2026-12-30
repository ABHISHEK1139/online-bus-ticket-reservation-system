# bus-service

Operator and bus management for the Online Bus Ticket Reservation System.
Seeded on a fresh database with 2 operators (APSRTC, TSRTC) and 4 buses
(ids 1-4, seat counts 40/36/45/30) that route-service schedules reference.

- **Port:** 8083
- **Database:** H2 file DB `./data/bus-service` by default;
  profile `mysql` uses MySQL database `bus_db`
  (`DB_USER` / `DB_PASSWORD` env vars).
- **Security:** stateless JWT (shared secret via `JWT_SECRET` env var).
  GET endpoints are public; create/update/delete require the ADMIN role.

## Endpoints

| Method | Path | Access | Description |
|---|---|---|---|
| GET | `/api/operators` | public | List operators |
| GET | `/api/operators/{id}` | public | Get operator |
| POST | `/api/operators` | ADMIN | Create operator `{name, contactEmail, phone}` |
| PUT | `/api/operators/{id}` | ADMIN | Update operator |
| DELETE | `/api/operators/{id}` | ADMIN | Delete operator |
| GET | `/api/buses?operatorId=` | public | List buses (optional operator filter) |
| GET | `/api/buses/{id}` | public | Get bus |
| POST | `/api/buses` | ADMIN | Create bus `{operatorId, busNumber, busType, totalSeats, amenities}` |
| PUT | `/api/buses/{id}` | ADMIN | Update bus |
| DELETE | `/api/buses/{id}` | ADMIN | Delete bus |

`busType` is one of `AC_SEATER`, `AC_SLEEPER`, `NON_AC_SEATER`, `VOLVO`.
Duplicate `busNumber` returns 409; unknown `operatorId` returns 400.

Swagger UI: `http://localhost:8083/swagger-ui.html`
Health: `http://localhost:8083/actuator/health`

## Run

From the project root:

```bash
mvn -pl bus-service -am spring-boot:run
# MySQL profile:
mvn -pl bus-service spring-boot:run -Dspring-boot.run.profiles=mysql
```
