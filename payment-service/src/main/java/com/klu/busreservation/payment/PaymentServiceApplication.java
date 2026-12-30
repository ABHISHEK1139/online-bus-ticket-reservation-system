package com.klu.busreservation.payment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Payment service: mock payment gateway, invoice generation, and the
 * internal confirm callback to booking-service.
 * scanBasePackages includes the shared `common` module.
 */
@SpringBootApplication(scanBasePackages = "com.klu.busreservation")
public class PaymentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaymentServiceApplication.class, args);
    }
}
