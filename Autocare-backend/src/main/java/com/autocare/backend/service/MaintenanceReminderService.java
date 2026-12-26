
package com.autocare.backend.service;

import com.autocare.backend.entity.MaintenanceReminder;
import com.autocare.backend.entity.Vehicle;
import com.autocare.backend.repository.MaintenanceReminderRepository;
import com.autocare.backend.repository.VehicleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class MaintenanceReminderService {

    private final MaintenanceReminderRepository reminderRepository;
    private final VehicleRepository vehicleRepository;

    public MaintenanceReminderService(
            MaintenanceReminderRepository reminderRepository,
            VehicleRepository vehicleRepository) {
        this.reminderRepository = reminderRepository;
        this.vehicleRepository = vehicleRepository;
    }

    public MaintenanceReminder createReminder(
            Long vehicleId, MaintenanceReminder reminder) {

        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Vehicle not found"));

        if (reminder == null ||
                reminder.getReminderType() == null ||
                reminder.getReminderType().isBlank() ||
                reminder.getDueDate() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Reminder type and due date are required");
        }

        if (reminder.getDueDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Due date cannot be in the past");
        }

        reminder.setReminderId(null);
        reminder.setVehicle(vehicle);
        reminder.setStatus("PENDING");
        reminder.setCreatedAt(null);
        reminder.setCompletedAt(null);

        return reminderRepository.save(reminder);
    }

    public List<MaintenanceReminder> getAllReminders() {
        return reminderRepository.findAll();
    }

    public MaintenanceReminder getReminderById(Long id) {
        return reminderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Reminder not found"));
    }

    public List<MaintenanceReminder> getRemindersByVehicle(Long vehicleId) {

        if (!vehicleRepository.existsById(vehicleId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Vehicle not found");
        }

        return reminderRepository.findByVehicleVehicleId(vehicleId);
    }

    public List<MaintenanceReminder> getUpcomingReminders() {

        LocalDate today = LocalDate.now();
        LocalDate next30Days = today.plusDays(30);

        return reminderRepository.findAll().stream()
                .filter(r -> "PENDING".equalsIgnoreCase(r.getStatus()))
                .filter(r -> !r.getDueDate().isBefore(today)
                        && !r.getDueDate().isAfter(next30Days))
                .toList();
    }

    public List<MaintenanceReminder> getOverdueReminders() {

        LocalDate today = LocalDate.now();

        return reminderRepository.findAll().stream()
                .filter(r -> "PENDING".equalsIgnoreCase(r.getStatus()))
                .filter(r -> r.getDueDate().isBefore(today))
                .toList();
    }

    public MaintenanceReminder updateReminderStatus(
            Long id, String status) {

        MaintenanceReminder reminder = getReminderById(id);

        if (status == null ||
                !(status.equalsIgnoreCase("PENDING")
                        || status.equalsIgnoreCase("COMPLETED")
                        || status.equalsIgnoreCase("CANCELLED"))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Status must be PENDING, COMPLETED or CANCELLED");
        }

        reminder.setStatus(status.toUpperCase());

        if ("COMPLETED".equalsIgnoreCase(status)) {
            reminder.setCompletedAt(LocalDateTime.now());
        } else {
            reminder.setCompletedAt(null);
        }

        return reminderRepository.save(reminder);
    }
}
