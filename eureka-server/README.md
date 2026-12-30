# eureka-server

Netflix Eureka service discovery server for the Online Bus Ticket Reservation
System. All microservices and the API gateway register themselves here.

- **Port:** 8761
- **Dashboard:** http://localhost:8761/
- **Health:** http://localhost:8761/actuator/health

## Endpoints

| Endpoint | Description |
|---|---|
| `GET /` | Eureka dashboard (registered instances) |
| `GET /eureka/apps` | Registry as XML/JSON |
| `GET /actuator/health` | Health check |

Services register against `http://localhost:8761/eureka/` (overridable in each
service via the `EUREKA_URL` environment variable). The server itself runs
standalone (`register-with-eureka: false`, `fetch-registry: false`).

## Run

From the project root:

```bash
mvn -pl eureka-server -am spring-boot:run
# or, after mvn package:
java -jar eureka-server/target/eureka-server-1.0.0.jar
```

Start this module first, before the gateway and the business services.
