package com.klu.busreservation.bus;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Operator and bus management service (port 8083).
 * Scans the shared common package for the JWT filter and error handler.
 */
@SpringBootApplication(scanBasePackages = {
        "com.klu.busreservation.bus",
        "com.klu.busreservation.common"
})
public class BusServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(BusServiceApplication.class, args);
    }
}
