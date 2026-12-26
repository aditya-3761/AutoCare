
package com.autocare.backend.controller;

import com.autocare.backend.entity.MaintenanceReminder;
import com.autocare.backend.service.MaintenanceReminderService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reminders")
public class MaintenanceReminderController {

    private final MaintenanceReminderService reminderService;

    public MaintenanceReminderController(
            MaintenanceReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @PostMapping("/vehicle/{vehicleId}")
    @PreAuthorize("hasRole('ADMIN')")
    public MaintenanceReminder createReminder(
            @PathVariable Long vehicleId,
            @RequestBody MaintenanceReminder reminder) {

        return reminderService.createReminder(vehicleId, reminder);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<MaintenanceReminder> getAllReminders() {
        return reminderService.getAllReminders();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public MaintenanceReminder getReminderById(
            @PathVariable Long id) {
        return reminderService.getReminderById(id);
    }

    @GetMapping("/vehicle/{vehicleId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    public List<MaintenanceReminder> getRemindersByVehicle(
            @PathVariable Long vehicleId) {
        return reminderService.getRemindersByVehicle(vehicleId);
    }

    @GetMapping("/upcoming")
    @PreAuthorize("hasRole('ADMIN')")
    public List<MaintenanceReminder> getUpcomingReminders() {
        return reminderService.getUpcomingReminders();
    }

    @GetMapping("/overdue")
    @PreAuthorize("hasRole('ADMIN')")
    public List<MaintenanceReminder> getOverdueReminders() {
        return reminderService.getOverdueReminders();
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public MaintenanceReminder updateStatus(
            @PathVariable Long id,
            @RequestParam String status) {
        return reminderService.updateReminderStatus(id, status);
    }
}
