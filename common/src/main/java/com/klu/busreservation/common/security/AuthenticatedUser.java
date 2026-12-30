package com.klu.busreservation.common.security;

/** Principal extracted from a validated JWT. */
public record AuthenticatedUser(Long userId, String email, String name, String role) {
    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
