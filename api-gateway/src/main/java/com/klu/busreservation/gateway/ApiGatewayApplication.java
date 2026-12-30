package com.klu.busreservation.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API gateway (Spring Cloud Gateway / WebFlux). Single entry point for the
 * React frontend: routes /api/** to the microservices, applies CORS and
 * validates JWTs on protected paths (see JwtAuthenticationGlobalFilter).
 */
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
