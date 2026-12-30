package com.klu.busreservation.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Notification service: consumes booking-events from Kafka and stores
 * per-passenger notifications.
 * scanBasePackages includes the shared `common` module.
 */
@SpringBootApplication(scanBasePackages = "com.klu.busreservation")
public class NotificationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
