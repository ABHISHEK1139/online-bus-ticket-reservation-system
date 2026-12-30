package com.klu.busreservation.common.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;
import java.time.Instant;

/**
 * Shared stateless security setup used by every resource service:
 * CSRF off, no sessions, JWT filter installed, JSON 401/403 responses.
 * Each service adds its own authorizeHttpRequests rules on top.
 */
public final class SecurityConfigSupport {

    private SecurityConfigSupport() {
    }

    public static HttpSecurity applyCommon(HttpSecurity http, JwtAuthenticationFilter jwtFilter) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> {
                })
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, e) -> writeError(res, 401, "Unauthorized", req.getRequestURI()))
                        .accessDeniedHandler((req, res, e) -> writeError(res, 403, "Forbidden", req.getRequestURI())))
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
    }

    private static void writeError(HttpServletResponse res, int status, String error, String path) throws IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.getWriter().write("{\"timestamp\":\"" + Instant.now() + "\",\"status\":" + status
                + ",\"error\":\"" + error + "\",\"message\":\"" + error
                + "\",\"path\":\"" + path + "\"}");
    }
}
