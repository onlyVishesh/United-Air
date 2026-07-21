package com.infy.unitedair.controller;

import com.infy.unitedair.config.JwtService;
import com.infy.unitedair.config.PasswordHashService;
import com.infy.unitedair.dto.AuthLoginRequest;
import com.infy.unitedair.dto.AuthRegisterRequest;
import com.infy.unitedair.dto.AuthResponse;
import com.infy.unitedair.entity.UserAccount;
import com.infy.unitedair.entity.UserRole;
import com.infy.unitedair.repository.UserAccountRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserAccountRepository userAccountRepository;
    private final PasswordHashService passwordHashService;
    private final JwtService jwtService;

    public AuthController(UserAccountRepository userAccountRepository,
                          PasswordHashService passwordHashService,
                          JwtService jwtService) {
        this.userAccountRepository = userAccountRepository;
        this.passwordHashService = passwordHashService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody AuthRegisterRequest request) {
        if (request.getUsername() == null || request.getUsername().isBlank()
                || request.getPassword() == null || request.getPassword().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "username and password are required"));
        }

        if (userAccountRepository.existsByUsername(request.getUsername())) {
            return ResponseEntity.status(409).body(Map.of("error", "username already exists"));
        }

        UserRole role = parseRole(request.getRole());

        UserAccount user = new UserAccount();
        user.setUserId((request.getUserId() == null || request.getUserId().isBlank())
                ? "USR-" + UUID.randomUUID().toString().substring(0, 8)
                : request.getUserId().trim());
        user.setUsername(request.getUsername().trim());
        user.setPassword(passwordHashService.hash(request.getPassword()));
        user.setRole(role);

        UserAccount saved = userAccountRepository.save(user);
        String token = jwtService.generateToken(saved.getUsername(), saved.getUserId(), saved.getRole().name());
        return ResponseEntity.ok(new AuthResponse(token, saved.getUserId(), saved.getUsername(), saved.getRole().name()));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthLoginRequest request) {
        UserAccount user = userAccountRepository.findByUsername(request.getUsername())
            .orElse(null);
        if (user == null || !passwordHashService.matches(request.getPassword(), user.getPassword())) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid credentials"));
        }

        String token = jwtService.generateToken(user.getUsername(), user.getUserId(), user.getRole().name());
        return ResponseEntity.ok(new AuthResponse(token, user.getUserId(), user.getUsername(), user.getRole().name()));
    }

    private UserRole parseRole(String roleText) {
        if (roleText == null || roleText.isBlank()) {
            return UserRole.PASSENGER;
        }
        String normalized = roleText.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
        return switch (normalized) {
            case "PASSENGER" -> UserRole.PASSENGER;
            case "AIRLINE_STAFF", "STAFF" -> UserRole.AIRLINE_STAFF;
            case "ADMIN" -> UserRole.ADMIN;
            default -> UserRole.PASSENGER;
        };
    }
}
