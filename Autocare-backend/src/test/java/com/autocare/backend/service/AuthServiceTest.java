
package com.autocare.backend.service;

import com.autocare.backend.dto.AdminPinLoginRequest;
import com.autocare.backend.dto.AuthResponse;
import com.autocare.backend.dto.LoginRequest;
import com.autocare.backend.dto.RegisterRequest;

import com.autocare.backend.entity.Customer;
import com.autocare.backend.entity.Role;
import com.autocare.backend.entity.User;

import com.autocare.backend.repository.CustomerRepository;
import com.autocare.backend.repository.RoleRepository;
import com.autocare.backend.repository.UserRepository;

import com.autocare.backend.security.JwtService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    private User user;
    private Role customerRole;
    private Role adminRole;

    @BeforeEach
    void setUp() {

        authService = new AuthService(
                userRepository,
                roleRepository,
                customerRepository,
                passwordEncoder,
                authenticationManager,
                jwtService
        );

        ReflectionTestUtils.setField(
                authService,
                "adminEmail",
                "admin@autocare.com"
        );

        customerRole = new Role("CUSTOMER");
        customerRole.setRoleId(1L);

        adminRole = new Role("ADMIN");
        adminRole.setRoleId(2L);

        user = new User();
        user.setUserId(10L);
        user.setFullName("Test User");
        user.setEmail("owner@example.com");
        user.setPassword("encoded-password");
        user.setActive(true);
        user.setRoles(Set.of(customerRole));
    }

    // ================= CUSTOMER REGISTRATION =================

    @Test
    void registerShouldCreateCustomerSuccessfully() {

        RegisterRequest request = new RegisterRequest();
        request.setFullName(" Test User ");
        request.setEmail(" OWNER@EXAMPLE.COM ");
        request.setPassword("password123");

        when(userRepository.existsByEmail("owner@example.com"))
                .thenReturn(false);

        when(roleRepository.findByRoleName("CUSTOMER"))
                .thenReturn(Optional.of(customerRole));

        when(passwordEncoder.encode("password123"))
                .thenReturn("encoded-password");

        when(userRepository.save(any(User.class)))
                .thenAnswer(inv -> {
                    User saved = inv.getArgument(0);
                    saved.setUserId(10L);
                    return saved;
                });

        when(customerRepository.findByEmail("owner@example.com"))
                .thenReturn(Optional.empty());

        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        when(jwtService.generateToken(any(UserDetails.class)))
                .thenReturn("test-jwt-token");

        AuthResponse result = authService.register(request);

        assertNotNull(result);
        assertEquals("test-jwt-token", result.getToken());
        assertEquals(10L, result.getUserId());
        assertEquals("Test User", result.getFullName());
        assertEquals("owner@example.com", result.getEmail());
        assertTrue(result.getRoles().contains("CUSTOMER"));

        verify(userRepository).save(any(User.class));
        verify(customerRepository).save(any(Customer.class));
    }

    @Test
    void registerShouldRejectNullRequest() {

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> authService.register(null)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void registerShouldRejectInvalidDetails() {

        RegisterRequest request = new RegisterRequest();
        request.setFullName("Test User");
        request.setEmail("owner@example.com");
        request.setPassword("123");

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> authService.register(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());

        verifyNoInteractions(userRepository);
    }

    @Test
    void registerShouldRejectDuplicateEmail() {

        RegisterRequest request = new RegisterRequest();
        request.setFullName("Test User");
        request.setEmail("owner@example.com");
        request.setPassword("password123");

        when(userRepository.existsByEmail("owner@example.com"))
                .thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> authService.register(request)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void registerShouldRejectMissingCustomerRole() {

        RegisterRequest request = new RegisterRequest();
        request.setFullName("Test User");
        request.setEmail("owner@example.com");
        request.setPassword("password123");

        when(userRepository.existsByEmail("owner@example.com"))
                .thenReturn(false);

        when(roleRepository.findByRoleName("CUSTOMER"))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> authService.register(request)
        );

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                ex.getStatusCode()
        );

        verify(userRepository, never()).save(any(User.class));
    }

    // ================= CUSTOMER LOGIN =================

    @Test
    void loginShouldAuthenticateSuccessfully() {

        LoginRequest request = new LoginRequest();
        request.setEmail(" OWNER@EXAMPLE.COM ");
        request.setPassword("password123");

        Authentication authentication = mock(Authentication.class);

        UserDetails userDetails =
                org.springframework.security.core.userdetails.User
                        .withUsername("owner@example.com")
                        .password("encoded-password")
                        .authorities("ROLE_CUSTOMER")
                        .build();

        when(authenticationManager.authenticate(
                any(UsernamePasswordAuthenticationToken.class)
        )).thenReturn(authentication);

        when(authentication.getPrincipal())
                .thenReturn(userDetails);

        when(userRepository.findByEmail("owner@example.com"))
                .thenReturn(Optional.of(user));

        when(jwtService.generateToken(userDetails))
                .thenReturn("login-jwt-token");

        AuthResponse result = authService.login(request);

        assertNotNull(result);
        assertEquals("login-jwt-token", result.getToken());
        assertEquals("owner@example.com", result.getEmail());
        assertEquals(10L, result.getUserId());

        verify(authenticationManager).authenticate(
                any(UsernamePasswordAuthenticationToken.class)
        );
    }

    @Test
    void loginShouldRejectNullRequest() {

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(null)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void loginShouldRejectMissingCredentials() {

        LoginRequest request = new LoginRequest();
        request.setEmail("");
        request.setPassword("");

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void loginShouldRejectInvalidPassword() {

        LoginRequest request = new LoginRequest();
        request.setEmail("owner@example.com");
        request.setPassword("wrong-password");

        when(authenticationManager.authenticate(
                any(UsernamePasswordAuthenticationToken.class)
        )).thenThrow(new BadCredentialsException("Invalid credentials"));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(request)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    // ================= ADMIN PIN LOGIN =================

    private AdminPinLoginRequest adminRequest(String pin) {

        AdminPinLoginRequest request = new AdminPinLoginRequest();
        request.setPin(pin);
        return request;
    }

    private User createAdmin() {

        User admin = new User();
        admin.setUserId(20L);
        admin.setFullName("System Admin");
        admin.setEmail("admin@autocare.com");
        admin.setPassword("encoded-admin-pin");
        admin.setActive(true);
        admin.setRoles(Set.of(adminRole));

        return admin;
    }

    @Test
    void adminLoginShouldAuthenticateSuccessfully() {

        User admin = createAdmin();

        when(userRepository.findByEmail("admin@autocare.com"))
                .thenReturn(Optional.of(admin));

        when(passwordEncoder.matches("1234", "encoded-admin-pin"))
                .thenReturn(true);

        when(userRepository.save(any(User.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        when(jwtService.generateToken(any(UserDetails.class)))
                .thenReturn("admin-jwt-token");

        AuthResponse result = authService.adminLogin(
                adminRequest("1234")
        );

        assertNotNull(result);
        assertEquals("admin-jwt-token", result.getToken());
        assertEquals("admin@autocare.com", result.getEmail());
        assertTrue(result.getRoles().contains("ADMIN"));

        assertEquals(0, admin.getFailedPinAttempts());

        verify(userRepository).save(admin);
    }

    @Test
    void adminLoginShouldRejectInvalidPinFormat() {

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> authService.adminLogin(adminRequest("12"))
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void adminLoginShouldRejectUnknownAdmin() {

        when(userRepository.findByEmail("admin@autocare.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> authService.adminLogin(adminRequest("1234"))
        );

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    void adminLoginShouldRejectInactiveAdmin() {

        User admin = createAdmin();
        admin.setActive(false);

        when(userRepository.findByEmail("admin@autocare.com"))
                .thenReturn(Optional.of(admin));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> authService.adminLogin(adminRequest("1234"))
        );

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());

        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    void adminLoginShouldRejectUserWithoutAdminRole() {

        User nonAdmin = new User();
        nonAdmin.setEmail("admin@autocare.com");
        nonAdmin.setPassword("encoded-password");
        nonAdmin.setActive(true);
        nonAdmin.setRoles(Set.of(customerRole));

        when(userRepository.findByEmail("admin@autocare.com"))
                .thenReturn(Optional.of(nonAdmin));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> authService.adminLogin(adminRequest("1234"))
        );

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    void adminLoginShouldRejectIncorrectPin() {

        User admin = createAdmin();

        when(userRepository.findByEmail("admin@autocare.com"))
                .thenReturn(Optional.of(admin));

        when(passwordEncoder.matches("9999", "encoded-admin-pin"))
                .thenReturn(false);

        when(userRepository.save(any(User.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> authService.adminLogin(adminRequest("9999"))
        );

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        assertEquals(1, admin.getFailedPinAttempts());

        verify(userRepository).save(admin);
    }

    @Test
    void adminLoginShouldLockAccountAfterFiveIncorrectAttempts() {

        User admin = createAdmin();
        admin.setFailedPinAttempts(4);

        when(userRepository.findByEmail("admin@autocare.com"))
                .thenReturn(Optional.of(admin));

        when(passwordEncoder.matches("9999", "encoded-admin-pin"))
                .thenReturn(false);

        when(userRepository.save(any(User.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> authService.adminLogin(adminRequest("9999"))
        );

        assertEquals(HttpStatus.LOCKED, ex.getStatusCode());
        assertEquals(5, admin.getFailedPinAttempts());
        assertNotNull(admin.getPinLockedUntil());

        verify(userRepository).save(admin);
    }
}
