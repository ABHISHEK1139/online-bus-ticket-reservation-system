package com.klu.busreservation.auth.service;

import com.klu.busreservation.auth.dto.AuthResponse;
import com.klu.busreservation.auth.dto.LoginRequest;
import com.klu.busreservation.auth.dto.RegisterRequest;
import com.klu.busreservation.auth.entity.Role;
import com.klu.busreservation.auth.entity.User;
import com.klu.busreservation.auth.exception.UnauthorizedException;
import com.klu.busreservation.auth.repository.UserRepository;
import com.klu.busreservation.common.exception.ConflictException;
import com.klu.busreservation.common.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerSuccessCreatesPassengerAndReturnsToken() {
        RegisterRequest request = new RegisterRequest(
                "Abhishek Kumar", "abhishek@example.com", "secret123", "9876543210");
        when(userRepository.existsByEmail("abhishek@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("$2a$10$hashed");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(42L);
            return user;
        });
        when(jwtUtil.generateToken(42L, "abhishek@example.com", "Abhishek Kumar", "PASSENGER"))
                .thenReturn("jwt-token");

        AuthResponse response = authService.register(request);

        assertEquals(42L, response.userId());
        assertEquals("Abhishek Kumar", response.name());
        assertEquals("abhishek@example.com", response.email());
        assertEquals("PASSENGER", response.role());
        assertEquals("jwt-token", response.token());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void registerDuplicateEmailThrowsConflict() {
        RegisterRequest request = new RegisterRequest(
                "Abhishek Kumar", "demo@klu.in", "secret123", "9876543210");
        when(userRepository.existsByEmail("demo@klu.in")).thenReturn(true);

        assertThrows(ConflictException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void loginSuccessReturnsToken() {
        User user = User.builder()
                .id(7L)
                .name("Demo Passenger")
                .email("demo@klu.in")
                .password("$2a$10$hashed")
                .phone("9000000002")
                .role(Role.PASSENGER)
                .build();
        when(userRepository.findByEmail("demo@klu.in")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("demo123", "$2a$10$hashed")).thenReturn(true);
        when(jwtUtil.generateToken(anyLong(), anyString(), anyString(), anyString()))
                .thenReturn("jwt-token");

        AuthResponse response = authService.login(new LoginRequest("demo@klu.in", "demo123"));

        assertEquals(7L, response.userId());
        assertEquals("demo@klu.in", response.email());
        assertEquals("PASSENGER", response.role());
        assertNotNull(response.token());
    }

    @Test
    void loginBadPasswordThrowsUnauthorized() {
        User user = User.builder()
                .id(7L)
                .name("Demo Passenger")
                .email("demo@klu.in")
                .password("$2a$10$hashed")
                .role(Role.PASSENGER)
                .build();
        when(userRepository.findByEmail("demo@klu.in")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "$2a$10$hashed")).thenReturn(false);

        assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("demo@klu.in", "wrong-password")));
    }

    @Test
    void loginUnknownEmailThrowsUnauthorized() {
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("nobody@example.com", "whatever1")));
    }
}
