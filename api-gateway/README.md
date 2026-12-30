# api-gateway

Spring Cloud Gateway (WebFlux) — the single entry point for the React
frontend. Routes `/api/**` to the microservices, applies CORS for the Vite
dev server, and validates JWTs on protected paths.

- **Port:** 8080
- **Health:** http://localhost:8080/actuator/health

## Routes

| Path | Service | Default URI (env override) |
|---|---|---|
| `/api/auth/**` | auth-service | `http://localhost:8081` (`AUTH_SERVICE_URL`) |
| `/api/passengers/**` | passenger-service | `http://localhost:8082` (`PASSENGER_SERVICE_URL`) |
| `/api/buses/**`, `/api/operators/**` | bus-service | `http://localhost:8083` (`BUS_SERVICE_URL`) |
| `/api/routes/**`, `/api/schedules/**` | route-service | `http://localhost:8084` (`ROUTE_SERVICE_URL`) |
| `/api/bookings/**` | booking-service | `http://localhost:8085` (`BOOKING_SERVICE_URL`) |
| `/api/payments/**` | payment-service | `http://localhost:8086` (`PAYMENT_SERVICE_URL`) |
| `/api/notifications/**` | notification-service | `http://localhost:8087` (`NOTIFICATION_SERVICE_URL`) |

Routes use explicit URIs so the system also runs without Eureka; the gateway
still registers with Eureka (`EUREKA_URL`, default
`http://localhost:8761/eureka/`) per the guidelines. Internal `/internal/**`
endpoints are deliberately not routed.

## Security

`JwtAuthenticationGlobalFilter` lets public paths through without a token:
`/api/auth/**` and read-only `GET /api/buses/**`, `/api/operators/**`,
`/api/routes/**`, `/api/schedules/**` (plus `/actuator/health` and CORS
preflight). Everything else needs `Authorization: Bearer <jwt>`; the gateway
verifies the HS256 signature/expiry (secret from `JWT_SECRET`) and forwards
`X-User-Id`, `X-User-Email`, `X-User-Role` headers downstream. Failures get
`401` with `{timestamp,status,error,message,path}` JSON. Services re-validate
the JWT themselves and enforce roles.

CORS allows origin `http://localhost:5173`, all methods/headers, no
credentials.

## Run

From the project root:

```bash
mvn -pl api-gateway -am spring-boot:run
# or, after mvn package:
java -jar api-gateway/target/api-gateway-1.0.0.jar
```
