
package com.autocare.backend.service;

import com.autocare.backend.dto.AuthResponse;
import com.autocare.backend.dto.LoginRequest;
import com.autocare.backend.dto.RegisterRequest;
import com.autocare.backend.dto.AdminPinLoginRequest;

import com.autocare.backend.entity.Role;
import com.autocare.backend.entity.User;
import com.autocare.backend.entity.Customer;

import com.autocare.backend.repository.RoleRepository;
import com.autocare.backend.repository.UserRepository;
import com.autocare.backend.repository.CustomerRepository;

import com.autocare.backend.security.JwtService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Value("${app.admin.email:admin@autocare.com}")
    private String adminEmail;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            CustomerRepository customerRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    // CUSTOMER REGISTRATION
    @Transactional
    public AuthResponse register(RegisterRequest request) {

        if (request == null ||
                request.getFullName() == null ||
                request.getFullName().isBlank() ||
                request.getEmail() == null ||
                request.getEmail().isBlank() ||
                request.getPassword() == null ||
                request.getPassword().length() < 8) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provide name, email and password of at least 8 characters");
        }

        String name = request.getFullName().trim();
        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already registered");
        }

        Role customerRole = roleRepository.findByRoleName("CUSTOMER")
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "CUSTOMER role not found"));

        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setActive(true);
        user.setRoles(Set.of(customerRole));

        User savedUser = userRepository.save(user);

        // Reuse an existing customer profile if one exists.
        Customer customer = customerRepository.findByEmail(email)
                .orElseGet(Customer::new);

        customer.setName(name);
        customer.setEmail(email);

        customerRepository.save(customer);

        UserDetails userDetails =
                org.springframework.security.core.userdetails.User
                        .withUsername(savedUser.getEmail())
                        .password(savedUser.getPassword())
                        .authorities("ROLE_CUSTOMER")
                        .build();

        String token = jwtService.generateToken(userDetails);

        return buildResponse(savedUser, token);
    }

    // CUSTOMER / MECHANIC LOGIN
    public AuthResponse login(LoginRequest request) {

        if (request == null ||
                request.getEmail() == null ||
                request.getEmail().isBlank() ||
                request.getPassword() == null ||
                request.getPassword().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Email and password are required");
        }

        String email = request.getEmail().trim().toLowerCase();

        try {

            Authentication authentication =
                    authenticationManager.authenticate(
                            new UsernamePasswordAuthenticationToken(
                                    email,
                                    request.getPassword()));

            UserDetails userDetails =
                    (UserDetails) authentication.getPrincipal();

            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "User not found"));

            String token = jwtService.generateToken(userDetails);

            return buildResponse(user, token);

        } catch (org.springframework.security.core.AuthenticationException ex) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password");
        }
    }

    // ADMIN PIN LOGIN
    public AuthResponse adminLogin(AdminPinLoginRequest request) {

        if (request == null ||
                request.getPin() == null ||
                !request.getPin().matches("\\d{4}")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Enter a valid 4-digit PIN");
        }

        String email = adminEmail.trim().toLowerCase();

        User admin = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Admin authentication failed"));

        boolean isAdmin = admin.getRoles().stream()
                .anyMatch(role -> "ADMIN".equals(role.getRoleName()));

        if (!admin.isActive() || !isAdmin) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Admin authentication failed");
        }

        LocalDateTime now = LocalDateTime.now();

        if (admin.getPinLockedUntil() != null) {

            if (now.isBefore(admin.getPinLockedUntil())) {
                throw new ResponseStatusException(
                        HttpStatus.LOCKED,
                        "Too many incorrect attempts. Try again later.");
            }

            admin.setPinLockedUntil(null);
            admin.setFailedPinAttempts(0);
            userRepository.save(admin);
        }

        if (!passwordEncoder.matches(
                request.getPin(),
                admin.getPassword())) {

            int attempts = admin.getFailedPinAttempts() + 1;

            admin.setFailedPinAttempts(attempts);

            if (attempts >= 5) {

                admin.setPinLockedUntil(now.plusMinutes(15));
                userRepository.save(admin);

                throw new ResponseStatusException(
                        HttpStatus.LOCKED,
                        "Five incorrect attempts. Account locked for 15 minutes.");
            }

            userRepository.save(admin);

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Incorrect PIN. Remaining attempts: " + (5 - attempts));
        }

        admin.setFailedPinAttempts(0);
        admin.setPinLockedUntil(null);

        userRepository.save(admin);

        UserDetails adminDetails =
                org.springframework.security.core.userdetails.User
                        .withUsername(admin.getEmail())
                        .password(admin.getPassword())
                        .authorities("ROLE_ADMIN")
                        .build();

        String token = jwtService.generateToken(adminDetails);

        return buildResponse(admin, token);
    }

    // BUILD AUTHENTICATION RESPONSE
    private AuthResponse buildResponse(User user, String token) {

        Set<String> roles = user.getRoles().stream()
                .map(Role::getRoleName)
                .collect(Collectors.toSet());

        return new AuthResponse(
                token,
                user.getUserId(),
                user.getFullName(),
                user.getEmail(),
                roles);
    }
}
