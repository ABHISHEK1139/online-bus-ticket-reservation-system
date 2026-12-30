# Online Bus Ticket Reservation System

**Capstone Project — Java Full Stack (Angular/React + Spring Boot Microservices)**
Case Study 14 · Abhishek Kumar (2300033822) · Batch 3 · Faculty: M Jogendra Kumar

An online bus reservation application where passengers search routes, view bus
availability, select seats, book tickets, pay online, cancel reservations and
download e-tickets — built as Spring Boot microservices behind an API gateway
with JWT security, Kafka event messaging and a React frontend.

## Architecture

```
                        ┌────────────────────┐
   React SPA (5173) ───▶│  API Gateway 8080  │  JWT validation, routing, CORS
                        └─────────┬──────────┘
        ┌──────────┬──────────┬───┴──────┬──────────┬───────────┬──────────────┐
   Auth 8081  Passenger  Bus 8083   Route 8084  Booking   Payment 8086  Notification
              8082                            8085                    8087
        └──────────┴──────────┴──────────┴────┬─────┴───────────┴──────▲──────┘
                                     Eureka Server 8761 (discovery)
                                     Kafka topic: booking-events ──────┘
                                     MySQL 8 (profile `mysql`) / H2 (dev)
```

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

## Functional modules (per case study)

1. Passenger registration and login (JWT, role-based: PASSENGER / ADMIN)
2. Bus and operator management (admin CRUD)
3. Route and schedule management (admin CRUD)
4. Bus search by source, destination and date
5. Seat availability and selection (live seat map, double-booking prevented)
6. Ticket booking with PNR generation
7. Online payment (UPI / Card / NetBanking mock) with invoice number
8. Ticket cancellation and refund status
9. Booking history, printable e-ticket, Kafka-driven notifications

**Scenario:** a passenger searches Vijayawada → Hyderabad, selects a bus and
seat, pays, and downloads the e-ticket.

## Quick start (no MySQL/Kafka needed)

Requirements: JDK 21, Maven 3.9+, Node 18+.

```bash
# 1. Build everything (runs all unit tests)
mvn clean package -DskipTests=false

# 2. Start all backend services (each in its own terminal, or use the script)
./start-all.sh          # Linux/macOS
start-all.bat           # Windows

# 3. Start the frontend
cd frontend && npm install && npm run dev
```

Open http://localhost:5173

**Demo accounts** (seeded automatically):

| Role | Email | Password |
|---|---|---|
| Admin | admin@klu.in | admin123 |
| Passenger | demo@klu.in | demo123 |

Seed data also includes 2 operators (APSRTC, TSRTC), 4 buses, 4 routes
(Vijayawada–Hyderabad, Vijayawada–Chennai, Hyderabad–Bangalore,
Vijayawada–Visakhapatnam) and schedules for the next 7 days.

Swagger UI per service, e.g. http://localhost:8085/swagger-ui.html
Eureka dashboard: http://localhost:8761

## Full stack with MySQL + Kafka

```bash
docker compose up -d        # MySQL 8 + Kafka (KRaft) + Kafka UI
```

Then start each service with the `mysql` profile:

```bash
java -jar auth-service/target/auth-service-1.0.0.jar --spring.profiles.active=mysql
# ... repeat per service, or set SPRING_PROFILES_ACTIVE=mysql for start-all.sh
```

Each service owns its database (`auth_db`, `passenger_db`, `bus_db`,
`route_db`, `booking_db`, `payment_db`, `notification_db`), created
automatically. Booking events flow booking-service → Kafka topic
`booking-events` → notification-service. Without Kafka the system still runs:
event publishing is asynchronous and failure-tolerant.

## Configuration (environment variables)

| Variable | Default | Used by |
|---|---|---|
| `JWT_SECRET` | dev secret | all services (change in production) |
| `INTERNAL_KEY` | `dev-internal-key` | booking/payment/notification internal calls |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | all services |
| `DB_USER` / `DB_PASSWORD` | `root` / `root` | mysql profile |
| `KAFKA_BOOTSTRAP` | `localhost:9092` | booking, notification |
| `VITE_API_URL` | `http://localhost:8080` | frontend |

## Testing

```bash
mvn test
```

JUnit 5 + Mockito unit tests cover the service layer of every business
service (booking seat conflicts, payment confirmation callback, JWT
issue/validation, schedule search enrichment, Kafka event handling, …).

## Project structure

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
├── docs/                   Architecture notes and viva Q&A
└── docker-compose.yml      MySQL + Kafka for local full-stack run
```

See `docs/viva-qa.md` for demonstration/viva preparation.
