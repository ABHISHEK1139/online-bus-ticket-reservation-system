# auth-service

Registration, login and JWT issuing for the Online Bus Ticket Reservation
System. Passwords are BCrypt-hashed; tokens are HS256 JWTs (24h expiry) with
claims `sub`=email, `userId`, `role` (`PASSENGER`|`ADMIN`), `name`.

- **Port:** 8081
- **Swagger UI:** http://localhost:8081/swagger-ui.html
- **Health:** http://localhost:8081/actuator/health

## Endpoints

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/api/auth/register` | public | Register `{name,email,password,phone}` → `201 {userId,name,email,role,token}`; duplicate email → `409` |
| POST | `/api/auth/login` | public | Login `{email,password}` → `{userId,name,email,role,token}`; bad credentials → `401` |
| GET | `/api/auth/me` | Bearer JWT | Current user `{userId,name,email,role}` |

Errors use the uniform shape `{timestamp,status,error,message,path}`.

Seeded accounts (created if absent): `admin@klu.in` / `admin123` (ADMIN),
`demo@klu.in` / `demo123` (PASSENGER).

## Configuration

- Default profile: H2 file DB at `./data/auth-service`.
- `mysql` profile: MySQL 8 database `auth_db`, credentials from
  `DB_USER` / `DB_PASSWORD` env vars.
- JWT secret from `JWT_SECRET` env var (same secret in gateway and services).
- Registers with Eureka at `EUREKA_URL` (default `http://localhost:8761/eureka/`).

## Run

From the project root:

```bash
mvn -pl auth-service -am spring-boot:run
# MySQL instead of H2:
mvn -pl auth-service -am spring-boot:run -Dspring-boot.run.profiles=mysql
# or, after mvn package:
java -jar auth-service/target/auth-service-1.0.0.jar
```
