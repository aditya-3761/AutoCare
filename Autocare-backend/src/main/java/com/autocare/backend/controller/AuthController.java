
package com.autocare.backend.controller;

import com.autocare.backend.dto.AuthResponse;
import com.autocare.backend.dto.LoginRequest;
import com.autocare.backend.dto.RegisterRequest;
import com.autocare.backend.dto.AdminPinLoginRequest;
import com.autocare.backend.service.AuthService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    // Customer registration
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @RequestBody RegisterRequest request) {

        AuthResponse response = authService.register(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Customer / Mechanic email-password login
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @RequestBody LoginRequest request) {

        AuthResponse response = authService.login(request);

        return ResponseEntity.ok(response);
    }

    // Single Admin PIN login
    @PostMapping("/admin-login")
    public ResponseEntity<AuthResponse> adminLogin(
            @RequestBody AdminPinLoginRequest request) {

        System.out.println("===== ADMIN LOGIN ENDPOINT REACHED =====");

        AuthResponse response = authService.adminLogin(request);

        System.out.println("===== ADMIN LOGIN SUCCESS =====");

        return ResponseEntity.ok(response);
    }
}
