package com.autocare.backend.service;

import com.autocare.backend.dto.MechanicCreateRequest;
import com.autocare.backend.entity.Mechanic;
import com.autocare.backend.entity.Role;
import com.autocare.backend.entity.User;
import com.autocare.backend.repository.MechanicRepository;
import com.autocare.backend.repository.RoleRepository;
import com.autocare.backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MechanicServiceTest {

    @Mock private MechanicRepository mechanicRepository;
    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks private MechanicService mechanicService;

    private Mechanic mechanic;

    @BeforeEach
    void setUp() {
        mechanic = new Mechanic();
        mechanic.setMechanicId(1L);
        mechanic.setName("Rahul Sharma");
        mechanic.setEmail("rahul@example.com");
        mechanic.setPhone("9876543210");
        mechanic.setSpecialization("Engine");
        mechanic.setAvailable(true);
        mechanic.setActive(true);
    }

    @Test
    void addMechanicShouldSaveMechanicAndLoginUser() {
        MechanicCreateRequest request = validCreateRequest();
        Role role = new Role("MECHANIC");

        when(mechanicRepository.existsByPhone("9876543210")).thenReturn(false);
        when(mechanicRepository.existsByEmail("rahul@example.com")).thenReturn(false);
        when(userRepository.existsByEmail("rahul@example.com")).thenReturn(false);
        when(roleRepository.findByRoleName("MECHANIC")).thenReturn(Optional.of(role));
        when(passwordEncoder.encode("Password123")).thenReturn("encoded-password");
        when(mechanicRepository.save(any(Mechanic.class))).thenAnswer(invocation -> {
            Mechanic saved = invocation.getArgument(0);
            saved.setMechanicId(1L);
            return saved;
        });

        Mechanic saved = mechanicService.addMechanic(request);

        assertEquals(1L, saved.getMechanicId());
        assertEquals("Rahul Sharma", saved.getName());
        assertEquals("rahul@example.com", saved.getEmail());
        assertEquals("9876543210", saved.getPhone());
        assertTrue(saved.isActive());
        assertNotNull(saved.getUser());
        assertEquals("encoded-password", saved.getUser().getPassword());
        verify(userRepository).save(any(User.class));
        verify(mechanicRepository).save(any(Mechanic.class));
    }

    @Test
    void addMechanicShouldRejectDuplicatePhone() {
        MechanicCreateRequest request = validCreateRequest();
        when(mechanicRepository.existsByPhone("9876543210")).thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> mechanicService.addMechanic(request));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(mechanicRepository, never()).save(any(Mechanic.class));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void addMechanicShouldRejectDuplicateEmail() {
        MechanicCreateRequest request = validCreateRequest();
        when(mechanicRepository.existsByPhone("9876543210")).thenReturn(false);
        when(mechanicRepository.existsByEmail("rahul@example.com")).thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> mechanicService.addMechanic(request));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(mechanicRepository, never()).save(any(Mechanic.class));
    }

    @Test
    void addMechanicShouldRejectPasswordMismatch() {
        MechanicCreateRequest request = validCreateRequest();
        request.setConfirmPassword("Different123");

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> mechanicService.addMechanic(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(mechanicRepository, userRepository, roleRepository, passwordEncoder);
    }

    @Test
    void getAllMechanicsShouldReturnRepositoryResults() {
        when(mechanicRepository.findAll()).thenReturn(List.of(mechanic));

        List<Mechanic> result = mechanicService.getAllMechanics();

        assertEquals(1, result.size());
        assertEquals("Rahul Sharma", result.get(0).getName());
    }

    @Test
    void getMechanicByIdShouldReturnMechanicWhenFound() {
        when(mechanicRepository.findById(1L)).thenReturn(Optional.of(mechanic));

        Mechanic result = mechanicService.getMechanicById(1L);

        assertSame(mechanic, result);
    }

    @Test
    void getMechanicByIdShouldReturnNotFoundWhenMissing() {
        when(mechanicRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> mechanicService.getMechanicById(99L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void updateAvailabilityShouldSaveNewAvailability() {
        when(mechanicRepository.findById(1L)).thenReturn(Optional.of(mechanic));
        when(mechanicRepository.save(any(Mechanic.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Mechanic updated = mechanicService.updateAvailability(1L, false);

        assertFalse(updated.isAvailable());
        verify(mechanicRepository).save(mechanic);
    }

    @Test
    void deactivateMechanicShouldDeactivateMechanicAndLinkedUser() {
        User user = new User();
        user.setActive(true);
        mechanic.setUser(user);
        when(mechanicRepository.findById(1L)).thenReturn(Optional.of(mechanic));
        when(mechanicRepository.save(any(Mechanic.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Mechanic updated = mechanicService.deactivateMechanic(1L);

        assertFalse(updated.isActive());
        assertFalse(updated.isAvailable());
        assertFalse(user.isActive());
        verify(userRepository).save(user);
        verify(mechanicRepository).save(mechanic);
    }

    @Test
    void reactivateMechanicShouldReactivateMechanicAndLinkedUser() {
        User user = new User();
        user.setActive(false);
        mechanic.setActive(false);
        mechanic.setAvailable(false);
        mechanic.setUser(user);
        when(mechanicRepository.findById(1L)).thenReturn(Optional.of(mechanic));
        when(mechanicRepository.save(any(Mechanic.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Mechanic updated = mechanicService.reactivateMechanic(1L);

        assertTrue(updated.isActive());
        assertTrue(updated.isAvailable());
        assertTrue(user.isActive());
        verify(userRepository).save(user);
        verify(mechanicRepository).save(mechanic);
    }

    private MechanicCreateRequest validCreateRequest() {
        MechanicCreateRequest request = new MechanicCreateRequest();
        request.setName("Rahul Sharma");
        request.setEmail(" Rahul@Example.com ");
        request.setPhone("9876543210");
        request.setSpecialization("Engine");
        request.setAvailable(true);
        request.setPassword("Password123");
        request.setConfirmPassword("Password123");
        return request;
    }
}
