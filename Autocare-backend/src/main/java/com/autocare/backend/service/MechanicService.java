
package com.autocare.backend.service;

import com.autocare.backend.dto.MechanicAccountRequest;
import com.autocare.backend.dto.MechanicCreateRequest;
import com.autocare.backend.entity.Mechanic;
import com.autocare.backend.entity.Role;
import com.autocare.backend.entity.User;
import com.autocare.backend.repository.MechanicRepository;
import com.autocare.backend.repository.RoleRepository;
import com.autocare.backend.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class MechanicService {

    private final MechanicRepository mechanicRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public MechanicService(
            MechanicRepository mechanicRepository,
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder) {

        this.mechanicRepository = mechanicRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Create mechanic and login account together
    @Transactional
    public Mechanic addMechanic(MechanicCreateRequest request) {

        String name = required(request.getName(), "Name is required");
        String email = normalizeEmail(request.getEmail());
        String phone = required(request.getPhone(), "Phone is required");

        validatePassword(request.getPassword(), request.getConfirmPassword());

        if (email.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Email is required for mechanic login");
        }

        if (mechanicRepository.existsByPhone(phone)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Phone number already exists");
        }

        if (mechanicRepository.existsByEmail(email)
                || userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Email already exists");
        }

        Role mechanicRole = roleRepository.findByRoleName("MECHANIC")
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "MECHANIC role not found. Check AdminInitializer."));

        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setActive(true);
        user.setRoles(Set.of(mechanicRole));

        userRepository.save(user);

        Mechanic mechanic = new Mechanic();
        mechanic.setName(name);
        mechanic.setEmail(email);
        mechanic.setPhone(phone);
        mechanic.setSpecialization(request.getSpecialization());
        mechanic.setAvailable(request.isAvailable());
        mechanic.setActive(true);
        mechanic.setUser(user);

        return mechanicRepository.save(mechanic);
    }

    // Create login for an existing mechanic
    @Transactional
    public Mechanic createMechanicAccount(
            Long id, MechanicAccountRequest request) {

        Mechanic mechanic = getMechanicById(id);

        if (!mechanic.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Reactivate this mechanic before creating a login");
        }

        if (mechanic.getUser() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This mechanic already has a login account");
        }

        String email = normalizeEmail(mechanic.getEmail());

        if (email.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Add an email to this mechanic before creating a login");
        }

        validatePassword(request.getPassword(), request.getConfirmPassword());

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists");
        }

        Role mechanicRole = roleRepository.findByRoleName("MECHANIC")
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "MECHANIC role not found"));

        User user = new User();
        user.setFullName(mechanic.getName());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setActive(true);
        user.setRoles(Set.of(mechanicRole));

        userRepository.save(user);

        mechanic.setUser(user);
        mechanic.setEmail(email);

        return mechanicRepository.save(mechanic);
    }

    public List<Mechanic> getAllMechanics() {
        return mechanicRepository.findAll();
    }

    public Mechanic getMechanicById(Long id) {
        return mechanicRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Mechanic not found"));
    }

    public List<Mechanic> getMechanicsByAvailability(boolean available) {
        return mechanicRepository.findByActiveAndAvailable(true, available);
    }

    public List<Mechanic> getMechanicsBySpecialization(String specialization) {
        return mechanicRepository.findByActiveAndAvailable(true, true)
                .stream()
                .filter(m -> m.getSpecialization() != null
                        && m.getSpecialization().equalsIgnoreCase(specialization))
                .toList();
    }

    @Transactional
    public Mechanic updateMechanic(Long id, Mechanic updatedMechanic) {

        Mechanic mechanic = getMechanicById(id);

        String name = required(updatedMechanic.getName(), "Name is required");
        String phone = required(updatedMechanic.getPhone(), "Phone is required");
        String email = normalizeEmail(updatedMechanic.getEmail());

        boolean duplicatePhone = mechanicRepository.findAll().stream()
                .anyMatch(m -> !m.getMechanicId().equals(id)
                        && m.getPhone().equals(phone));

        if (duplicatePhone) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Phone number already exists");
        }

        boolean duplicateMechanicEmail = mechanicRepository.findAll().stream()
                .anyMatch(m -> !m.getMechanicId().equals(id)
                        && m.getEmail() != null
                        && m.getEmail().equalsIgnoreCase(email));

        if (duplicateMechanicEmail) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Email already exists");
        }

        User linkedUser = mechanic.getUser();

        if (linkedUser != null) {
            if (email.isEmpty()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Email is required for a mechanic with a login account");
            }

            userRepository.findByEmail(email).ifPresent(existing -> {
                if (!existing.getUserId().equals(linkedUser.getUserId())) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT, "Email already belongs to another account");
                }
            });

            linkedUser.setEmail(email);
            linkedUser.setFullName(name);
            userRepository.save(linkedUser);
        } else if (!email.isEmpty() && userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Email already belongs to another account");
        }

        mechanic.setName(name);
        mechanic.setPhone(phone);
        mechanic.setEmail(email);
        mechanic.setSpecialization(updatedMechanic.getSpecialization());

        return mechanicRepository.save(mechanic);
    }

    @Transactional
    public Mechanic updateAvailability(Long id, boolean available) {

        Mechanic mechanic = getMechanicById(id);

        if (!mechanic.isActive() && available) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Reactivate the mechanic before setting availability");
        }

        mechanic.setAvailable(available);
        return mechanicRepository.save(mechanic);
    }

    @Transactional
    public Mechanic deactivateMechanic(Long id) {

        Mechanic mechanic = getMechanicById(id);

        mechanic.setActive(false);
        mechanic.setAvailable(false);

        if (mechanic.getUser() != null) {
            mechanic.getUser().setActive(false);
            userRepository.save(mechanic.getUser());
        }

        return mechanicRepository.save(mechanic);
    }

    @Transactional
    public Mechanic reactivateMechanic(Long id) {

        Mechanic mechanic = getMechanicById(id);

        mechanic.setActive(true);
        mechanic.setAvailable(true);

        if (mechanic.getUser() != null) {
            mechanic.getUser().setActive(true);
            userRepository.save(mechanic.getUser());
        }

        return mechanicRepository.save(mechanic);
    }

    public void deleteMechanic(Long id) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Permanent deletion is disabled. Use deactivate instead.");
    }

    private void validatePassword(String password, String confirmPassword) {

        if (password == null || password.length() < 8) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must contain at least 8 characters");
        }

        if (confirmPassword == null || !password.equals(confirmPassword)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Passwords do not match");
        }
    }

    private String required(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        return value.trim();
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
