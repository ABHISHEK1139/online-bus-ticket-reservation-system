# passenger-service

Passenger profile management for the Online Bus Ticket Reservation System.
Profiles are keyed by the `userId` issued by auth-service (carried in the JWT)
and auto-created from JWT claims (`name`, `email`) on first access.

- **Port:** 8082
- **Database:** H2 file DB `./data/passenger-service` by default;
  profile `mysql` uses MySQL database `passenger_db`
  (`DB_USER` / `DB_PASSWORD` env vars).
- **Security:** stateless JWT (shared secret via `JWT_SECRET` env var).
  All endpoints require authentication; listing all profiles is ADMIN-only.

## Endpoints

| Method | Path | Access | Description |
|---|---|---|---|
| GET | `/api/passengers/me` | authenticated | My profile (auto-created if absent) |
| PUT | `/api/passengers/me` | authenticated | Update my profile `{name, phone, age, gender, address}` |
| GET | `/api/passengers` | ADMIN | List all passenger profiles |

Swagger UI: `http://localhost:8082/swagger-ui.html`
Health: `http://localhost:8082/actuator/health`

## Run

From the project root:

```bash
mvn -pl passenger-service -am spring-boot:run
# MySQL profile:
mvn -pl passenger-service spring-boot:run -Dspring-boot.run.profiles=mysql
```
