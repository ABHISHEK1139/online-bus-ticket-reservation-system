package com.klu.busreservation.auth.config;

import com.klu.busreservation.auth.entity.Role;
import com.klu.busreservation.auth.entity.User;
import com.klu.busreservation.auth.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Seeds the demo accounts if they do not exist yet:
 * admin@klu.in / admin123 (ADMIN) and demo@klu.in / demo123 (PASSENGER).
 */
@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedUsers(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            seed(userRepository, passwordEncoder,
                    "Admin", "admin@klu.in", "admin123", "9000000001", Role.ADMIN);
            seed(userRepository, passwordEncoder,
                    "Demo Passenger", "demo@klu.in", "demo123", "9000000002", Role.PASSENGER);
        };
    }

    private void seed(UserRepository repo, PasswordEncoder encoder,
                      String name, String email, String rawPassword, String phone, Role role) {
        if (!repo.existsByEmail(email)) {
            repo.save(User.builder()
                    .name(name)
                    .email(email)
                    .password(encoder.encode(rawPassword))
                    .phone(phone)
                    .role(role)
                    .build());
        }
    }
}
