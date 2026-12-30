<p align="center">
  <img src="docs/images/banner.svg" alt="Online Bus Ticket Reservation System" width="100%"/>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-21-orange?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21"/>
  <img src="https://img.shields.io/badge/Spring_Boot-3.3-6DB33F?style=for-the-badge&logo=springboot&logoColor=white" alt="Spring Boot"/>
  <img src="https://img.shields.io/badge/Spring_Cloud-Gateway_·_Eureka-6DB33F?style=for-the-badge&logo=spring&logoColor=white" alt="Spring Cloud"/>
  <img src="https://img.shields.io/badge/React-18-61DAFB?style=for-the-badge&logo=react&logoColor=black" alt="React"/>
  <img src="https://img.shields.io/badge/MySQL-8-4479A1?style=for-the-badge&logo=mysql&logoColor=white" alt="MySQL"/>
  <img src="https://img.shields.io/badge/Apache_Kafka-Events-231F20?style=for-the-badge&logo=apachekafka&logoColor=white" alt="Kafka"/>
  <img src="https://img.shields.io/badge/JWT-Security-000000?style=for-the-badge&logo=jsonwebtokens&logoColor=white" alt="JWT"/>
</p>

<p align="center">
  <b>Capstone Project — Java Full Stack</b><br/>
  Case Study 14 · Abhishek Kumar (2300033822) · Batch 3 · Faculty: M Jogendra Kumar<br/>
  KL University (Koneru Lakshmaiah University), Vijayawada
</p>

---

An online bus reservation application where passengers **search routes, view bus
availability, select seats, book tickets, pay online, cancel reservations and
download e-tickets** — built as **Spring Boot microservices** behind an API
gateway with JWT security, Kafka event messaging and a React frontend.

> **Scenario:** a passenger searches **Vijayawada → Hyderabad**, selects a bus
> and seat, pays online, and downloads the e-ticket.

<p align="center">
  <img src="docs/images/booking-flow.svg" alt="Passenger booking flow" width="100%"/>
</p>

## Functional modules

| # | Module | User workflow | Services |
|---|---|---|---|
| 1 | Passenger Registration and Login | Register, sign in with email and password, and manage a passenger profile. | AuthService, PassengerService |
| 2 | Bus and Operator Management | Administrators maintain operator records, bus numbers, bus types and seating capacity. | BusService |
| 3 | Route and Schedule Management | Administrators assign buses to routes and set travel dates, departure and arrival times, and fares. | RouteService, BusService |
| 4 | Bus Search | Search by origin, destination and date. Compare upcoming departures and fares. | RouteService, BusService |
| 5 | Seat Availability and Selection | View taken seats and select available ones. The server rechecks availability before saving. | BookingService, RouteService |
| 6 | Ticket Booking | Enter passenger details, reserve seats and receive a PNR. Download or print the e-ticket after confirmation. | BookingService |
| 7 | Online Payment | Choose UPI, card or net banking. The simulated gateway checks the fare, confirms the booking and issues an invoice number. | PaymentService, BookingService |
| 8 | Ticket Cancellation and Refund | Cancel before departure to release the seats. Paid bookings receive a simulated full refund. | BookingService, PaymentService |
| 9 | Booking History | Open **My Bookings** to review journeys, resume payment, view confirmed tickets or check refund status. | BookingService, PaymentService |

**Notifications** support the booking lifecycle. Passengers can retrieve their notifications through `GET /api/notifications/my` and mark individual messages as read.

## Common microservices architecture

<p align="center">
  <img src="docs/images/architecture.svg" alt="React client, Spring Cloud Gateway, seven business services, Eureka, MySQL and Kafka" width="100%"/>
</p>

### Frontend, gateway and discovery

| Component | Port | Role |
|---|---:|---|
| [React 18 and Vite](frontend/src) | 5173 | React Router handles the passenger pages and admin dashboard. Forms use Axios to call the gateway and attach the signed-in user's bearer token. |
| [Spring Cloud Gateway](api-gateway) | 8080 | Routes API calls, handles CORS and validates JWTs on protected requests. The local demo uses HTTP. Passengers can browse schedules before signing in. |
| [Eureka Server](eureka-server) | 8761 | Provides service registration and discovery. The gateway also has explicit service URLs, so the integration tests can run with Eureka disabled. |

### Spring Boot services and data ownership

The backend uses Java 21 and Spring Boot 3.3.5. The common **UserService** role maps to **PassengerService**. **BusService** and **RouteService** split the business-specific work. Each service uses Spring Data JPA and Hibernate with its own MySQL database, or H2 for local development.

| Service | Port | Gateway paths | MySQL database | Responsibility |
|---|---:|---|---|---|
| [AuthService](auth-service) | 8081 | `/api/auth` | `auth_db` | Accounts, BCrypt password hashes, roles and JWT issuance |
| [PassengerService](passenger-service) | 8082 | `/api/passengers` | `passenger_db` | Passenger profiles and contact details |
| [BusService](bus-service) | 8083 | `/api/buses`, `/api/operators` | `bus_db` | Fleet, operators and capacity |
| [RouteService](route-service) | 8084 | `/api/routes`, `/api/schedules` | `route_db` | Routes, schedules, search and fares |
| [BookingService](booking-service) | 8085 | `/api/bookings` | `booking_db` | Seat reservations, PNRs, journey details, cancellations and event publishing |
| [PaymentService](payment-service) | 8086 | `/api/payments` | `payment_db` | Fare verification, mock charges, invoices and refunds |
| [NotificationService](notification-service) | 8087 | `/api/notifications` | `notification_db` | Kafka consumption, passenger notifications and read status |

The [common library](common) shares Spring Security filters, JWT utilities and error handling. Services enforce ownership and admin permissions. Booking and payment callbacks use internal endpoints protected by `X-Internal-Key` outside the public gateway.

### Booking, payment and Kafka event flow

1. **Search.** RouteService finds upcoming Vijayawada → Hyderabad schedules and gets bus details from BusService.
2. **Reserve.** BookingService checks the selected seats, calculates the fare and saves the itinerary with status `PENDING_PAYMENT`. A per-schedule lock serializes reservations within one BookingService instance.
3. **Confirm.** PaymentService checks the booking and amount, then calls BookingService to confirm. The passenger can now download an offline HTML ticket or print it to PDF.
4. **Cancel.** BookingService releases the seats and requests a refund for a paid booking. Pending refunds retry every 30 seconds. Unpaid cancellations require no refund.

After each successful booking transaction, BookingService publishes the corresponding event to the **Apache Kafka** topic `booking-events` on port `9092`. NotificationService consumes the event and saves a passenger notification in MySQL on port `3306`.

| Booking transition | Kafka event | Passenger notification |
|---|---|---|
| New reservation → `PENDING_PAYMENT` | `BOOKING_CREATED` | PNR, seats and payment reminder |
| Payment confirmed → `CONFIRMED` | `BOOKING_CONFIRMED` | Confirmation, PNR and seats |
| Reservation → `CANCELLED` | `BOOKING_CANCELLED` | Cancellation and PNR |

NotificationService uses the booking ID, PNR and event type to suppress duplicate deliveries. Storage failures reach the Kafka retry handler. Publishing is asynchronous and failed sends are logged, so a broker outage can still cause missed notifications.

## 🚀 Quick Start (no MySQL/Kafka needed)

**Requirements:** JDK 21, Maven 3.9+, Node 18+

```bash
# 1. Build everything (runs all unit tests)
mvn clean package

# 2. Start all backend services
bash start-all.sh          # Linux/macOS
start-all.bat           # Windows

# 3. Start the frontend
cd frontend && npm ci && npm run dev
```

Then open **http://localhost:5173**

### 👤 Demo Accounts (seeded automatically)

| Role | Email | Password |
|---|---|---|
| 🛡️ Admin | `admin@klu.in` | `admin123` |
| 🧑 Passenger | `demo@klu.in` | `demo123` |

Seed data also includes 2 operators (APSRTC, TSRTC), 4 buses, 4 routes
(Vijayawada–Hyderabad, Vijayawada–Chennai, Hyderabad–Bangalore,
Vijayawada–Visakhapatnam) and schedules for the next 7 days.

- 📘 Swagger UI per service, e.g. http://localhost:8085/swagger-ui.html
- 🧭 Eureka dashboard: http://localhost:8761

## 🐳 Full Stack with MySQL + Kafka

```bash
docker compose up -d --wait    # MySQL 8 + Kafka (KRaft)
```

Build with `mvn package` first. Once both containers are healthy, run
`SPRING_PROFILES_ACTIVE=mysql bash start-all.sh` on Linux/macOS. On Windows
use PowerShell:

```powershell
$env:SPRING_PROFILES_ACTIVE = "mysql"
.\start-all.bat
```

In a second terminal, run `npm --prefix frontend ci` and `npm --prefix frontend run dev`. To start a backend service individually, use the `mysql` profile as shown for AuthService below.

```bash
java -jar auth-service/target/auth-service-1.0.0.jar --spring.profiles.active=mysql
# ... repeat per service, or set SPRING_PROFILES_ACTIVE=mysql for start-all.sh
```

For a local demo, Compose binds MySQL and Kafka to loopback. Set `DB_PASSWORD`
before the first launch to override the demo password for both Compose and the
services. An existing volume retains its original MySQL credentials.

## ⚙️ Configuration (environment variables)

| Variable | Default | Used by |
|---|---|---|
| `JWT_SECRET` | dev secret | all services (change in production) |
| `INTERNAL_KEY` | `dev-internal-key` | booking/payment/notification internal calls |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | all services |
| `DB_USER` / `DB_PASSWORD` | `root` / `root` | mysql profile |
| `DB_SSL_MODE` | `REQUIRED` | MySQL Connector/J TLS mode |
| `KAFKA_BOOTSTRAP` | `localhost:9092` | booking, notification |
| `PAYMENT_SERVICE_URL` | `http://localhost:8086` | BookingService refund requests |
| `VITE_API_URL` | `http://localhost:8080` | frontend |

## Test results

The latest verified backend build at [cee06a6](https://github.com/ABHISHEK1139/online-bus-ticket-reservation-system/commit/cee06a6) passed **62 of 62 Maven tests** with **0 failures, 0 errors and 0 skipped**. These JUnit and Mockito tests cover service logic and Spring application startup.

| Maven module | Passed | Maven module | Passed |
|---|---:|---|---:|
| AuthService | 6 | PassengerService | 5 |
| BusService | 9 | RouteService | 9 |
| BookingService | 10 | PaymentService | 11 |
| NotificationService | 8 | Common library | 2 |
| API Gateway | 1 | Eureka Server | 1 |

### Integration and browser checks

These checks ran separately from the Maven suite. The live integration runs used the API gateway and all seven business services with Eureka disabled.

| Check | Result | Observed behavior |
|---|---|---|
| React production build | Passed | Vite generated the production bundle. |
| Chrome passenger journey with H2 | Passed | Registered a passenger, searched Vijayawada → Hyderabad, selected a seat, paid and downloaded an HTML ticket. The file contained the passenger, route, bus number and confirmed status. Cancellation showed the refund in history. |
| MySQL 8.0.46 | Passed | All seven databases initialized. Two cancelled bookings each retained a ₹605 refunded payment and three notification rows. |
| Booking API | Passed | A seat conflict and a duplicate payment returned HTTP 409. An incorrect fare returned HTTP 400. Cancellation released the seat. |
| Apache Kafka 3.8.0 | Passed | Each booking produced creation, confirmation and cancellation notifications. Replaying the first three events left exactly three rows for that PNR. |
| Container restart | Passed | The first booking and refund survived a MySQL and Kafka restart. A second booking cycle passed. The consumer reached offset 9 of 9 with zero lag. |

**Scope:** The tests used real MySQL and Kafka containers. Payment and refund operations used the project's simulated gateway. No funds moved.

### Reproduce the checks

Run the following from the repository root. The [booking smoke test](scripts/booking-smoke.mjs) expects running services and a seeded departure for tomorrow. Use a demo database because the test creates a passenger and retains the cancelled booking and payment history.

| Check | Command |
|---|---|
| Backend tests and packaging | `mvn clean package` |
| Frontend production build | `npm --prefix frontend ci && npm --prefix frontend run build` |
| Booking flow with H2 | `node scripts/booking-smoke.mjs` |
| Booking flow with MySQL and Kafka | `node scripts/booking-smoke.mjs --kafka` |

The Kafka option also checks the passenger profile and waits up to 45 seconds for all three notifications. To repeat the persistence check, run `docker compose restart`, wait for both containers to become healthy with `docker compose up -d --wait`, then rerun the Kafka smoke test. The replay and browser checks were verified separately.

For the ticket check, open **My Bookings → View Ticket → Download E-Ticket** after payment. Open the downloaded file offline and compare the PNR, itinerary and seats with the booking. Then cancel before departure and refresh **My Bookings** to check the refund. Journey times use India Standard Time.

## 📁 Project Structure

```
├── common/                 Shared JWT security, error handling
├── eureka-server/          Service discovery
├── api-gateway/            Spring Cloud Gateway + JWT filter
├── auth-service/           AuthService
├── passenger-service/      PassengerService
├── bus-service/            BusService
├── route-service/          RouteService
├── booking-service/        BookingService (+ Kafka producer)
├── payment-service/        PaymentService
├── notification-service/   NotificationService (+ Kafka consumer)
├── frontend/               React SPA
├── scripts/                Booking and Kafka smoke test
├── docs/                   Diagrams, architecture notes and viva Q&A
└── docker-compose.yml      MySQL + Kafka for local full-stack run
```

See [`docs/viva-qa.md`](docs/viva-qa.md) for demonstration/viva preparation.

---

<p align="center">
  Made for the Java Full Stack capstone · KL University · 2026
</p>
