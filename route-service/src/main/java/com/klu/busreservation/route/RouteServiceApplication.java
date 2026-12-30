package com.klu.busreservation.route;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Routes, schedules and bus search service (port 8084).
 * Scans the shared common package for the JWT filter and error handler.
 */
@SpringBootApplication(scanBasePackages = {
        "com.klu.busreservation.route",
        "com.klu.busreservation.common"
})
public class RouteServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(RouteServiceApplication.class, args);
    }
}
