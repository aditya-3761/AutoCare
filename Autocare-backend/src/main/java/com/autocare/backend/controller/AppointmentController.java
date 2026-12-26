
package com.autocare.backend.controller;

import com.autocare.backend.entity.Appointment;
import com.autocare.backend.service.AppointmentService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(
            AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    // ==========================================
    // ADMIN APIs
    // ==========================================

    // CREATE APPOINTMENT - ADMIN
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Appointment> createAppointment(
            @RequestBody Appointment appointment) {

        return new ResponseEntity<>(
                appointmentService.createAppointment(appointment),
                HttpStatus.CREATED);
    }

    // GET ALL APPOINTMENTS - ADMIN
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Appointment>> getAllAppointments() {

        return ResponseEntity.ok(
                appointmentService.getAllAppointments());
    }

    // GET APPOINTMENT BY ID - ADMIN
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Appointment> getAppointmentById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                appointmentService.getAppointmentById(id));
    }

    // GET CUSTOMER APPOINTMENTS - ADMIN
    @GetMapping("/customer/{customerId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Appointment>> getByCustomer(
            @PathVariable Long customerId) {

        return ResponseEntity.ok(
                appointmentService.getAppointmentsByCustomer(customerId));
    }

    // GET VEHICLE APPOINTMENTS - ADMIN
    @GetMapping("/vehicle/{vehicleId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Appointment>> getByVehicle(
            @PathVariable Long vehicleId) {

        return ResponseEntity.ok(
                appointmentService.getAppointmentsByVehicle(vehicleId));
    }

    // FILTER BY STATUS - ADMIN
    @GetMapping("/status/{status}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Appointment>> getByStatus(
            @PathVariable String status) {

        return ResponseEntity.ok(
                appointmentService.getAppointmentsByStatus(status));
    }

    // ASSIGN MECHANIC - ADMIN
    @PatchMapping("/{id}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Appointment> assignMechanic(
            @PathVariable Long id,
            @RequestParam Long mechanicId) {

        return ResponseEntity.ok(
                appointmentService.assignMechanic(id, mechanicId));
    }

    // UPDATE APPOINTMENT STATUS - ADMIN
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Appointment> updateStatus(
            @PathVariable Long id,
            @RequestParam String status) {

        return ResponseEntity.ok(
                appointmentService.updateAppointmentStatus(id, status));
    }

    // DELETE APPOINTMENT - ADMIN
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> deleteAppointment(
            @PathVariable Long id) {

        appointmentService.deleteAppointment(id);

        return ResponseEntity.ok(
                "Appointment deleted successfully");
    }

    // ==========================================
    // CUSTOMER APIs
    // ==========================================

    // CREATE APPOINTMENT - LOGGED-IN CUSTOMER
    @PostMapping("/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Appointment> createMyAppointment(
            @RequestBody Appointment appointment,
            Authentication authentication) {

        return new ResponseEntity<>(
                appointmentService.createAppointmentForCustomer(
                        appointment,
                        authentication.getName()),
                HttpStatus.CREATED);
    }

    // GET LOGGED-IN CUSTOMER'S APPOINTMENTS
    @GetMapping("/my-appointments")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<List<Appointment>> getMyAppointments(
            Authentication authentication) {

        return ResponseEntity.ok(
                appointmentService.getMyAppointments(
                        authentication.getName()));
    }

    // CANCEL MY APPOINTMENT - CUSTOMER
    @PatchMapping("/{id}/customer-cancel")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Appointment> cancelMyAppointment(
            @PathVariable Long id,
            Authentication authentication) {

        return ResponseEntity.ok(
                appointmentService.cancelMyAppointment(
                        id,
                        authentication.getName()));
    }

    // ==========================================
    // MECHANIC APIs
    // ==========================================

    // GET LOGGED-IN MECHANIC'S JOBS
    @GetMapping("/mechanic/my-jobs")
    @PreAuthorize("hasRole('MECHANIC')")
    public ResponseEntity<List<Appointment>> getMyMechanicJobs(
            Authentication authentication) {

        return ResponseEntity.ok(
                appointmentService.getMyMechanicJobs(
                        authentication.getName()));
    }

}
