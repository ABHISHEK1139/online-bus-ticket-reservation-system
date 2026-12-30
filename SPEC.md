# Online Bus Ticket Reservation System — Build Spec

Student: Abhishek Kumar (2300033822), Batch 3, faculty M Jogendra Kumar.
Case study 14 from Capstone_Project.docx. Stack per guidelines: React frontend,
Spring Boot microservices, Spring Security + JWT, MySQL, REST APIs, Apache
Kafka, Swagger/OpenAPI, JUnit/Mockito.

## Versions
- Java 21, Spring Boot 3.3.5, Spring Cloud 2023.0.3
- jjwt 0.12.6 (api/impl/jackson), springdoc-openapi-starter-webmvc-ui 2.6.0
- H2 (default/dev profile), MySQL connector-j (profile `mysql`)
- spring-kafka (booking + notification only)

## Modules and ports
| Module | Port | Responsibility |
|---|---|---|
| common | - | JwtUtil, ApiError, GlobalExceptionHandler base, security helpers |
| eureka-server | 8761 | Service discovery |
| api-gateway | 8080 | Routing + JWT validation filter |
| auth-service | 8081 | Register/login, BCrypt, JWT issue |
| passenger-service | 8082 | Passenger profile CRUD |
| bus-service | 8083 | Operators + buses CRUD |
| route-service | 8084 | Routes + schedules + search |
| booking-service | 8085 | Seat map, booking, cancel, Kafka producer |
| payment-service | 8086 | Mock payment + invoice |
| notification-service | 8087 | Kafka consumer + notification list |
| frontend | 5173 (dev) | React + Vite SPA |

Base package: `com.klu.busreservation.<module>` (e.g. `.auth`, `.booking`).
GroupId `com.klu.busreservation`, version `1.0.0`.

## Security contract
- JWT HS256. Secret: env `JWT_SECRET`, default
  `dev-only-secret-key-change-me-32chars-minimum!!` (same in every service).
- Claims: `sub`=email, `userId` (long), `role` (`PASSENGER`|`ADMIN`), `name`.
  Expiry 24h.
- Gateway: public paths `/api/auth/**`, `GET /api/buses/**`,
  `GET /api/operators/**`, `GET /api/routes/**`, `GET /api/schedules/**`.
  Everything else requires `Authorization: Bearer <jwt>`; gateway validates
  signature/expiry and forwards `X-User-Id`, `X-User-Email`, `X-User-Role`.
- Services also validate JWT themselves (stateless filter from common) and
  enforce roles: writes to buses/operators/routes/schedules are ADMIN-only;
  bookings/payments/notifications/passenger profile are owner-or-ADMIN.
- Internal service-to-service calls use header `X-Internal-Key` =
  env `INTERNAL_KEY`, default `dev-internal-key`. Internal endpoints live
  under `/internal/**` and are NOT routed by the gateway.

## API contract (through gateway, prefix as shown)
Auth:
- POST /api/auth/register {name,email,password,phone} -> 201 {userId,name,email,role,token}
- POST /api/auth/login {email,password} -> {userId,name,email,role,token}
- GET /api/auth/me -> {userId,name,email,role}
Passenger:
- GET /api/passengers/me ; PUT /api/passengers/me {name,phone,age,gender,address}
- GET /api/passengers (ADMIN)
Bus:
- GET /api/operators ; POST/PUT/DELETE /api/operators[/{id}] (ADMIN)
- GET /api/buses ; GET /api/buses/{id} ; POST/PUT/DELETE (ADMIN)
  Bus: {id,operatorId,busNumber,busType(AC_SEATER|AC_SLEEPER|NON_AC_SEATER|VOLVO),totalSeats,amenities}
Route:
- GET /api/routes ; POST/PUT/DELETE (ADMIN) Route:{id,source,destination,distanceKm}
- GET /api/schedules?source=&destination=&date=yyyy-MM-dd -> list with route+bus summary
- GET /api/schedules/{id} -> {id,routeId,source,destination,busId,busNumber,busType,totalSeats,departureTime,arrivalTime,fare,travelDate}
- POST/PUT/DELETE /api/schedules (ADMIN) {routeId,busId,travelDate,departureTime,arrivalTime,fare}
Booking:
- GET /api/bookings/seats/{scheduleId} -> {scheduleId,totalSeats,bookedSeats:[..],fare}
- POST /api/bookings {scheduleId,seatNumbers:[..],passengerName,passengerAge,passengerGender}
  -> 201 {id,pnr,scheduleId,seatNumbers,totalFare,status:PENDING_PAYMENT,...}
- GET /api/bookings/my ; GET /api/bookings/{id} ; POST /api/bookings/{id}/cancel
- POST /internal/bookings/{id}/confirm (internal key) -> status CONFIRMED
Payment:
- POST /api/payments {bookingId,amount,method(UPI|CARD|NETBANKING)} -> {id,bookingId,amount,status:SUCCESS,transactionRef,invoiceNumber}
  On success payment-service calls booking-service /internal/bookings/{id}/confirm.
- GET /api/payments/my ; GET /api/payments/booking/{bookingId}
Notification:
- GET /api/notifications/my
- Kafka topic `booking-events`: booking-service publishes JSON
  {type:BOOKING_CREATED|BOOKING_CONFIRMED|BOOKING_CANCELLED, bookingId, pnr,
   userId, email, message, timestamp}. notification-service consumes and
  stores Notification rows. Producer must be failure-tolerant (async,
  log-and-continue) so booking works with no broker. Consumer must not
  block startup when broker is down.

## Cross-service calls (RestClient, base URLs from env with localhost defaults)
- booking-service -> route-service GET /api/schedules/{id} (forward JWT)
  env ROUTE_SERVICE_URL default http://localhost:8084
- payment-service -> booking-service POST /internal/bookings/{id}/confirm
  env BOOKING_SERVICE_URL default http://localhost:8085

## Data / seed
- Each service: own DB. Default profile H2 file DB under ./data/<service>
  (ddl-auto update). Profile `mysql`: MySQL 8, DB per service
  (auth_db, passenger_db, ...), user/pass from env DB_USER/DB_PASSWORD.
- Seed if empty (CommandLineRunner): auth: admin@klu.in/admin123 (ADMIN),
  demo@klu.in/demo123 (PASSENGER). bus: 2 operators, 4 buses.
  route: routes Vijayawada-Hyderabad, Vijayawada-Chennai, Hyderabad-Bangalore,
  Vijayawada-Visakhapatnam; schedules for next 7 days, 2 departures/day/route.
  NOTE: bus/route seed IDs must line up: buses seeded with explicit ids 1-4,
  routes 1-4, schedules reference busId 1-4.
- Eureka: register all services; eureka client defaultZone
  http://localhost:8761/eureka/ (env EUREKA_URL). Gateway routes use
  explicit localhost URIs (env-overridable) so the system also runs
  without Eureka; discovery is present per guidelines.

## Every service must have
- spring-boot-starter-web, data-jpa (except gateway/eureka), security
  (except eureka), validation, actuator, eureka-client (except eureka),
  springdoc-openapi, H2 + mysql-connector-j runtime, starter-test.
- application.yml with port, app name, datasource (H2 default + mysql
  profile), jpa, eureka, jwt secret, logging.
- Global exception handler -> {timestamp,status,error,message,path}.
- Bean validation on request DTOs; proper 400/401/403/404/409 codes.
  Seat double-booking -> 409. Duplicate email -> 409.
- Unit tests (JUnit 5 + Mockito) for service layer: at least 3 per
  business service, plus contextLoads. Tests must pass with H2, no Kafka,
  no Eureka (disable eureka client in test properties where needed).
- A README.md per module: purpose, port, endpoints, how to run.

## Frontend (React + Vite, react-router-dom, axios)
- API base http://localhost:8080 (VITE_API_URL env override).
- Pages: Home/Search (source, destination, date), Results, Login, Register,
  SeatSelection (seat grid, booked seats disabled), Checkout/Payment,
  MyBookings, Ticket view (PNR, details, print button), Profile,
  Admin (buses, routes, schedules CRUD tables) guarded by ADMIN role.
- Auth context storing JWT in localStorage; axios interceptor adds header;
  401 -> redirect to login. Clean CSS (no UI framework needed).
- Must `npm install` and `npm run build` successfully.

## Build / verify (VM)
JAVA_HOME=~/workspace/tools/jdk21
MAVEN_OPTS="-Djava.net.preferIPv4Stack=true"
~/workspace/tools/maven/bin/mvn test   (from repo root)
Maven Central goes through local proxy mirror already configured in
/root/.m2/settings.xml. Do not change settings.xml.
