
package com.autocare.backend.config;

import com.autocare.backend.entity.Role;
import com.autocare.backend.entity.User;
import com.autocare.backend.repository.RoleRepository;
import com.autocare.backend.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;

@Configuration
public class AdminInitializer {

    @Value("${app.admin.email:admin@autocare.com}")
    private String adminEmail;

    @Value("${app.admin.name:AutoCare Administrator}")
    private String adminName;

    @Value("${app.admin.pin:}")
    private String adminPin;

    @Bean
    CommandLineRunner initializeRolesAndAdmin(
            RoleRepository roleRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {

            String[] roleNames = {"ADMIN", "CUSTOMER", "MECHANIC"};

            for (String roleName : roleNames) {
                if (!roleRepository.existsByRoleName(roleName)) {
                    roleRepository.save(new Role(roleName));
                }
            }

            if (adminPin == null || !adminPin.matches("\\d{4}")) {
                throw new IllegalStateException(
                        "Configure app.admin.pin with exactly 4 digits."
                );
            }

            String email = adminEmail.trim().toLowerCase();

            Role adminRole = roleRepository.findByRoleName("ADMIN")
                    .orElseThrow(() ->
                            new IllegalStateException("ADMIN role missing"));

            User admin = userRepository.findByEmail(email)
                    .orElseGet(User::new);

            boolean newAdmin = admin.getUserId() == null;

            if (newAdmin) {
                admin.setFullName(adminName);
                admin.setEmail(email);
                admin.setActive(true);
                admin.setFailedPinAttempts(0);
                admin.setPinLockedUntil(null);
            }

            // Ensure the account has ADMIN authority
            if (admin.getRoles() == null) {
                admin.setRoles(new HashSet<>());
            }

            admin.getRoles().add(adminRole);

            // Configuration is the source of truth for the admin PIN.
            // The raw PIN is never stored in the database.
            admin.setPassword(passwordEncoder.encode(adminPin));

            userRepository.save(admin);

            System.out.println(
                    "AutoCare admin initialized: " + email
            );
        };
    }
}
