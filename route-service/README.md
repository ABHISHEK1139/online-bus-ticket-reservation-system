# route-service

Routes, schedules and bus search for the Online Bus Ticket Reservation
System. Seeded on a fresh database with 4 routes (ids 1-4:
Vijayawada-Hyderabad 275 km, Vijayawada-Chennai 430 km,
Hyderabad-Bangalore 570 km, Vijayawada-Visakhapatnam 350 km) and schedules
for the next 7 days — 2 departures per route per day (06:00 and 21:30),
busId rotating 1-4, fares 499-1299.

Schedule responses are joined with the route source/destination and enriched
with `busNumber`, `busType` and `totalSeats` fetched from bus-service
(`BUS_SERVICE_URL` env var, default `http://localhost:8083`) via RestClient.
If bus-service is unreachable those fields are null and search still works.

- **Port:** 8084
- **Database:** H2 file DB `./data/route-service` by default;
  profile `mysql` uses MySQL database `route_db`
  (`DB_USER` / `DB_PASSWORD` env vars).
- **Security:** stateless JWT (shared secret via `JWT_SECRET` env var).
  GET endpoints are public; create/update/delete require the ADMIN role.

## Endpoints

| Method | Path | Access | Description |
|---|---|---|---|
| GET | `/api/routes` | public | List routes |
| GET | `/api/routes/{id}` | public | Get route |
| POST | `/api/routes` | ADMIN | Create route `{source, destination, distanceKm}` |
| PUT | `/api/routes/{id}` | ADMIN | Update route |
| DELETE | `/api/routes/{id}` | ADMIN | Delete route |
| GET | `/api/schedules?source=&destination=&date=yyyy-MM-dd` | public | Search schedules (all params optional; no date = today onwards) |
| GET | `/api/schedules/{id}` | public | Get schedule with route + bus summary |
| POST | `/api/schedules` | ADMIN | Create schedule `{routeId, busId, travelDate, departureTime, arrivalTime, fare}` |
| PUT | `/api/schedules/{id}` | ADMIN | Update schedule |
| DELETE | `/api/schedules/{id}` | ADMIN | Delete schedule |

Schedule response shape:
`{id, routeId, source, destination, busId, busNumber, busType, totalSeats, departureTime, arrivalTime, fare, travelDate}`

Swagger UI: `http://localhost:8084/swagger-ui.html`
Health: `http://localhost:8084/actuator/health`

## Run

From the project root:

```bash
mvn -pl route-service -am spring-boot:run
# MySQL profile:
mvn -pl route-service spring-boot:run -Dspring-boot.run.profiles=mysql
```
