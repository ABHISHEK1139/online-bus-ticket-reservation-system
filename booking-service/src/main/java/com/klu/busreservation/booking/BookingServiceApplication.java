package com.klu.busreservation.booking;

import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Booking service: seat map, ticket booking/cancellation, internal confirm
 * endpoint for payment-service, and Kafka booking-event publishing.
 * scanBasePackages includes the shared `common` module (JWT filter,
 * exception handler).
 */
@EnableScheduling
@SpringBootApplication(scanBasePackages = "com.klu.busreservation")
public class BookingServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(BookingServiceApplication.class, args);
    }
}
