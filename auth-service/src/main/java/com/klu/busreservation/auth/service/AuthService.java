package com.klu.busreservation.auth.service;

import com.klu.busreservation.auth.dto.AuthResponse;
import com.klu.busreservation.auth.dto.LoginRequest;
import com.klu.busreservation.auth.dto.RegisterRequest;
import com.klu.busreservation.auth.dto.UserResponse;
import com.klu.busreservation.auth.entity.Role;
import com.klu.busreservation.auth.entity.User;
import com.klu.busreservation.auth.exception.UnauthorizedException;
import com.klu.busreservation.auth.repository.UserRepository;
import com.klu.busreservation.common.exception.ConflictException;
import com.klu.busreservation.common.exception.ResourceNotFoundException;
import com.klu.busreservation.common.security.AuthenticatedUser;
import com.klu.busreservation.common.security.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registration and login. Passwords are BCrypt-hashed; on success a JWT
 * (claims: sub=email, userId, role, name) is issued via the shared JwtUtil.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email already registered: " + email);
        }
        User user = User.builder()
                .name(request.name().trim())
                .email(email)
                .password(passwordEncoder.encode(request.password()))
                .phone(request.phone())
                .role(Role.PASSENGER)
                .build();
        User saved = userRepository.save(user);
        return toAuthResponse(saved);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new UnauthorizedException("Invalid email or password");
        }
        return toAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public UserResponse me(AuthenticatedUser principal) {
        if (principal == null) {
            throw new UnauthorizedException("Authentication required");
        }
        User user = userRepository.findByEmail(principal.email())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + principal.email()));
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole().name());
    }

    private AuthResponse toAuthResponse(User user) {
        String token = jwtUtil.generateToken(
                user.getId(), user.getEmail(), user.getName(), user.getRole().name());
        return new AuthResponse(user.getId(), user.getName(), user.getEmail(),
                user.getRole().name(), token);
    }
}
