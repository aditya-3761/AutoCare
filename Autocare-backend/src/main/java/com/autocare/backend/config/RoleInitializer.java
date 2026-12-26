
package com.autocare.backend.config;

import com.autocare.backend.entity.Role;
import com.autocare.backend.repository.RoleRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RoleInitializer {

    @Bean
    public CommandLineRunner initializeRoles(RoleRepository roleRepository) {

        return args -> {

            String[] roles = {"CUSTOMER", "ADMIN", "MECHANIC"};

            for (String roleName : roles) {

                if (!roleRepository.existsByRoleName(roleName)) {
                    Role role = new Role();
                    role.setRoleName(roleName);
                    roleRepository.save(role);
                }
            }

            System.out.println("AutoCare roles initialized successfully!");
        };
    }
}
