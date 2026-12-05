package com.oyunadasi.controller;

import com.oyunadasi.dto.AuthDtos.AuthResponse;
import com.oyunadasi.dto.AuthDtos.GuestAuthRequest;
import com.oyunadasi.dto.AuthDtos.LoginRequest;
import com.oyunadasi.dto.AuthDtos.RegisterRequest;
import com.oyunadasi.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/guest")
    public ResponseEntity<AuthResponse> guest(@Valid @RequestBody(required = false) GuestAuthRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.guestLogin(request));
    }
}
