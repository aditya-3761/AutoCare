package com.autocare.backend.service;

import com.autocare.backend.entity.MaintenanceReminder;
import com.autocare.backend.entity.Vehicle;
import com.autocare.backend.repository.MaintenanceReminderRepository;
import com.autocare.backend.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MaintenanceReminderServiceTest {

    private MaintenanceReminderRepository reminderRepository;
    private VehicleRepository vehicleRepository;
    private MaintenanceReminderService service;

    @BeforeEach
    void setUp() {
        reminderRepository = mock(MaintenanceReminderRepository.class);
        vehicleRepository = mock(VehicleRepository.class);
        service = new MaintenanceReminderService(reminderRepository, vehicleRepository);
    }

    @Test
    void createReminderShouldSavePendingReminderForExistingVehicle() {
        Vehicle vehicle = new Vehicle();
        MaintenanceReminder reminder = new MaintenanceReminder();
        reminder.setReminderType("OIL_CHANGE");
        reminder.setDueDate(LocalDate.now().plusDays(7));

        when(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle));
        when(reminderRepository.save(reminder)).thenReturn(reminder);

        MaintenanceReminder result = service.createReminder(10L, reminder);

        assertSame(reminder, result);
        assertSame(vehicle, result.getVehicle());
        assertEquals("PENDING", result.getStatus());
        verify(reminderRepository).save(reminder);
    }

    @Test
    void createReminderShouldRejectPastDueDate() {
        when(vehicleRepository.findById(10L)).thenReturn(Optional.of(new Vehicle()));
        MaintenanceReminder reminder = new MaintenanceReminder();
        reminder.setReminderType("SERVICE");
        reminder.setDueDate(LocalDate.now().minusDays(1));

        assertThrows(ResponseStatusException.class,
                () -> service.createReminder(10L, reminder));
        verify(reminderRepository, never()).save(any());
    }

    @Test
    void createReminderShouldReturnNotFoundWhenVehicleDoesNotExist() {
        when(vehicleRepository.findById(99L)).thenReturn(Optional.empty());
        MaintenanceReminder reminder = new MaintenanceReminder();
        reminder.setReminderType("SERVICE");
        reminder.setDueDate(LocalDate.now().plusDays(1));

        assertThrows(ResponseStatusException.class,
                () -> service.createReminder(99L, reminder));
        verify(reminderRepository, never()).save(any());
    }

    @Test
    void updateReminderStatusShouldSetCompletionTimestamp() {
        MaintenanceReminder reminder = new MaintenanceReminder();
        reminder.setReminderId(1L);
        reminder.setStatus("PENDING");
        when(reminderRepository.findById(1L)).thenReturn(Optional.of(reminder));
        when(reminderRepository.save(reminder)).thenReturn(reminder);

        MaintenanceReminder result = service.updateReminderStatus(1L, "completed");

        assertEquals("COMPLETED", result.getStatus());
        assertNotNull(result.getCompletedAt());
        verify(reminderRepository).save(reminder);
    }

    @Test
    void updateReminderStatusShouldRejectUnsupportedStatus() {
        MaintenanceReminder reminder = new MaintenanceReminder();
        when(reminderRepository.findById(1L)).thenReturn(Optional.of(reminder));

        assertThrows(ResponseStatusException.class,
                () -> service.updateReminderStatus(1L, "IN_PROGRESS"));
        verify(reminderRepository, never()).save(any());
    }

    @Test
    void upcomingAndOverdueQueriesShouldFilterPendingReminders() {
        MaintenanceReminder upcoming = reminder(LocalDate.now().plusDays(5), "PENDING");
        MaintenanceReminder overdue = reminder(LocalDate.now().minusDays(2), "PENDING");
        MaintenanceReminder completed = reminder(LocalDate.now().minusDays(1), "COMPLETED");
        when(reminderRepository.findAll()).thenReturn(List.of(upcoming, overdue, completed));

        assertEquals(List.of(upcoming), service.getUpcomingReminders());
        assertEquals(List.of(overdue), service.getOverdueReminders());
    }

    private MaintenanceReminder reminder(LocalDate dueDate, String status) {
        MaintenanceReminder reminder = new MaintenanceReminder();
        reminder.setDueDate(dueDate);
        reminder.setStatus(status);
        return reminder;
    }
}
