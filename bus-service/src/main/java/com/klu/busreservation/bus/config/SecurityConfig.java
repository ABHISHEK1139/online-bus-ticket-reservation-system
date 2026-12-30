package com.klu.busreservation.bus.config;

import com.klu.busreservation.common.security.JwtAuthenticationFilter;
import com.klu.busreservation.common.security.SecurityConfigSupport;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        SecurityConfigSupport.applyCommon(http, jwtFilter)
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/actuator/info",
                                "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
                                "/h2-console/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/operators/**", "/api/buses/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/operators/**", "/api/buses/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/operators/**", "/api/buses/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/operators/**", "/api/buses/**").hasRole("ADMIN")
                        .anyRequest().authenticated());
        return http.build();
    }
}
