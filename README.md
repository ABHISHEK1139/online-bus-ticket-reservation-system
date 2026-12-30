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

## ✨ Features

| # | Module | What it does |
|---|---|---|
| 1 | 🔐 Authentication | Passenger registration & login, BCrypt passwords, JWT tokens, role-based access (PASSENGER / ADMIN) |
| 2 | 🚌 Bus Management | Admin CRUD for operators and buses |
| 3 | 🛣️ Route Management | Admin CRUD for routes and schedules |
| 4 | 🔍 Bus Search | Search by source, destination and journey date |
| 5 | 💺 Seat Selection | Live seat map — double-booking prevented even under parallel requests |
| 6 | 🎟️ Booking | Ticket booking with auto-generated PNR |
| 7 | 💳 Online Payment | UPI / Card / NetBanking (mock gateway) with invoice number, amount verified against fare |
| 8 | ↩️ Cancellation | Cancel before departure with refund status tracking |
| 9 | 📩 Notifications | Kafka-driven booking notifications, downloadable e-tickets and booking history |

## 🏗️ Architecture

<p align="center">
  <img src="docs/images/architecture.svg" alt="System architecture" width="100%"/>
</p>

| Service | Port | Responsibility |
|---|---|---|
| eureka-server | 8761 | Service discovery |
| api-gateway | 8080 | Routing, JWT validation, CORS |
| auth-service | 8081 | Registration, login, BCrypt, JWT issue |
| passenger-service | 8082 | Passenger profiles |
| bus-service | 8083 | Operators and buses |
| route-service | 8084 | Routes, schedules, bus search |
| booking-service | 8085 | Seat map, booking, cancellation, Kafka producer |
| payment-service | 8086 | Online payment (mock gateway), invoices |
| notification-service | 8087 | Kafka consumer, booking notifications |
| frontend | 5173 | React + Vite SPA |

**Stack:** Java 21 · Spring Boot 3.3 · Spring Cloud (Gateway, Eureka) ·
Spring Security + JWT (HS256) · Spring Data JPA/Hibernate · MySQL 8 (H2 for
zero-setup dev) · Apache Kafka · Swagger/OpenAPI (springdoc) · JUnit 5 +
Mockito · React 18 + Vite + React Router + Axios.

## 🚀 Quick Start (no MySQL/Kafka needed)

**Requirements:** JDK 21, Maven 3.9+, Node 18+

```bash
# 1. Build everything (runs all unit tests)
mvn clean package

# 2. Start all backend services
./start-all.sh          # Linux/macOS
start-all.bat           # Windows

# 3. Start the frontend
cd frontend && npm install && npm run dev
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
`SPRING_PROFILES_ACTIVE=mysql ./start-all.sh` on Linux/macOS. On Windows
use PowerShell:

```powershell
$env:SPRING_PROFILES_ACTIVE = "mysql"
.\start-all.bat
```

Alternatively start each service with the `mysql` profile:

```bash
java -jar auth-service/target/auth-service-1.0.0.jar --spring.profiles.active=mysql
# ... repeat per service, or set SPRING_PROFILES_ACTIVE=mysql for start-all.sh
```

Each service owns its database (`auth_db`, `passenger_db`, `bus_db`,
`route_db`, `booking_db`, `payment_db`, `notification_db`), created
automatically. Booking events flow booking-service → Kafka topic
`booking-events` → notification-service. Without Kafka the system still runs:
events are sent asynchronously after the booking transaction commits. Failed
sends are logged, so a broker outage can still result in missed notifications.
Replaying an already stored lifecycle event does not create a second notification.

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
| `VITE_API_URL` | `http://localhost:8080` | frontend |

## 🧪 Testing

```bash
mvn test
```

The Maven suite covers service logic and Spring context startup. For a live
round trip, start the services using the default H2 profile and run from the
repository root with Node 18 or newer:

```bash
node scripts/booking-smoke.mjs
```

With the MySQL profile and Kafka running, use `node scripts/booking-smoke.mjs --kafka`
instead. This also checks the passenger profile and waits up to 45 seconds for
one creation, confirmation and cancellation notification for the same PNR.
Run against a demo database only. The passenger, cancelled booking, payment
and notifications remain in history.

The script creates a test passenger and searches Vijayawada to Hyderabad for
tomorrow. It verifies seat conflicts, fare validation, mock UPI payment,
confirmation, ticket details, history, cancellation, refund and seat release.

In **My Bookings**, resume unpaid reservations with **Pay now**. For a confirmed
booking, choose **View Ticket → Download E-Ticket** to save an offline HTML file,
or use **Print Ticket** to save a PDF. Journey times use India Standard Time.

The demo gateway simulates charges and full refunds. Cancelling a confirmed
booking before departure releases the seat and requests a refund. BookingService
retries pending refunds every 30 seconds. Refresh history to see the result.
Set `PAYMENT_SERVICE_URL` if PaymentService is outside localhost:8086.
Unpaid cancellations release seats without creating refunds.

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
├── docs/                   Diagrams, architecture notes and viva Q&A
└── docker-compose.yml      MySQL + Kafka for local full-stack run
```

See [`docs/viva-qa.md`](docs/viva-qa.md) for demonstration/viva preparation.

---

<p align="center">
  Made for the Java Full Stack capstone · KL University · 2026
</p>
