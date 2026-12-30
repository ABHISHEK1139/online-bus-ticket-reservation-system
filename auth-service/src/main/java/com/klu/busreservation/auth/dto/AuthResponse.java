package com.klu.busreservation.auth.dto;

/** Returned by register and login; carries the freshly issued JWT. */
public record AuthResponse(Long userId, String name, String email, String role, String token) {
}
