package com.klu.busreservation.passenger;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Passenger profile service (port 8082).
 * Scans the shared common package for the JWT filter and error handler.
 */
@SpringBootApplication(scanBasePackages = {
        "com.klu.busreservation.passenger",
        "com.klu.busreservation.common"
})
public class PassengerServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PassengerServiceApplication.class, args);
    }
}
