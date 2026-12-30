#!/usr/bin/env bash
# Starts every backend service from its built jar (mvn package first).
# Set SPRING_PROFILES_ACTIVE=mysql to run against MySQL + Kafka (docker compose up -d).
set -e
cd "$(dirname "$0")"
SERVICES="eureka-server api-gateway auth-service passenger-service bus-service route-service booking-service payment-service notification-service"
mkdir -p logs
for s in $SERVICES; do
  jar=$(ls $s/target/$s-*.jar | grep -v original | head -1)
  echo "Starting $s ($jar)"
  nohup java -jar "$jar" > "logs/$s.log" 2>&1 &
  sleep 2
done
echo "All services starting. Gateway: http://localhost:8080  Eureka: http://localhost:8761"
echo "Frontend: cd frontend && npm install && npm run dev"
