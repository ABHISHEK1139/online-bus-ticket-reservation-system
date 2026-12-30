package com.klu.busreservation.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Auth service: registration, login, BCrypt password hashing, JWT issuing.
 * Scans the shared `common` package for JwtUtil, the JWT filter and the
 * global exception handler.
 */
@SpringBootApplication(scanBasePackages = {
        "com.klu.busreservation.auth",
        "com.klu.busreservation.common"
})
public class AuthServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApplication.class, args);
    }
}
