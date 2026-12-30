package com.klu.busreservation.common;

import com.klu.busreservation.common.security.AuthenticatedUser;
import com.klu.busreservation.common.security.JwtUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private final JwtUtil jwt = new JwtUtil("dev-only-secret-key-change-me-32chars-minimum!!", 86400000);

    @Test
    void generatedTokenParsesBackToSameUser() {
        String token = jwt.generateToken(7L, "demo@klu.in", "Demo User", "PASSENGER");
        AuthenticatedUser user = jwt.toUser(jwt.parse(token));
        assertEquals(7L, user.userId());
        assertEquals("demo@klu.in", user.email());
        assertEquals("PASSENGER", user.role());
        assertFalse(user.isAdmin());
    }

    @Test
    void tamperedTokenIsInvalid() {
        String token = jwt.generateToken(1L, "a@b.in", "A", "ADMIN");
        assertFalse(jwt.isValid(token + "x"));
        assertTrue(jwt.isValid(token));
    }
}
