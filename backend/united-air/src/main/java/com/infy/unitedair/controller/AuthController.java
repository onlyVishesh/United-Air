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

}
