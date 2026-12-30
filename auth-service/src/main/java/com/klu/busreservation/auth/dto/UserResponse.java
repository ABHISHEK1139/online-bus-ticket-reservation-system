package com.klu.busreservation.auth.dto;

/** Current-user view returned by GET /api/auth/me. */
public record UserResponse(Long userId, String name, String email, String role) {
}
