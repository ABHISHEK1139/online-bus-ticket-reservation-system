@echo off
rem Starts every backend service from its built jar (mvn package first).
rem Set SPRING_PROFILES_ACTIVE=mysql to run against MySQL + Kafka.
cd /d %~dp0
for %%s in (eureka-server api-gateway auth-service passenger-service bus-service route-service booking-service payment-service notification-service) do (
  start "%%s" java -jar %%s\target\%%s-1.0.0.jar
  timeout /t 2 >nul
)
echo All services starting. Gateway: http://localhost:8080  Eureka: http://localhost:8761
echo Frontend: cd frontend ^&^& npm install ^&^& npm run dev
