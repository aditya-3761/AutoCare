
package com.autocare.backend.service;

import com.autocare.backend.entity.Appointment;
import com.autocare.backend.entity.Customer;
import com.autocare.backend.entity.Mechanic;
import com.autocare.backend.entity.Vehicle;

import com.autocare.backend.repository.AppointmentRepository;
import com.autocare.backend.repository.CustomerRepository;
import com.autocare.backend.repository.MechanicRepository;
import com.autocare.backend.repository.VehicleRepository;
import com.autocare.backend.repository.ServiceRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;
    private final ServiceRepository serviceRepository;
    private final MechanicRepository mechanicRepository;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            CustomerRepository customerRepository,
            VehicleRepository vehicleRepository,
            ServiceRepository serviceRepository,
            MechanicRepository mechanicRepository) {

        this.appointmentRepository = appointmentRepository;
        this.customerRepository = customerRepository;
        this.vehicleRepository = vehicleRepository;
        this.serviceRepository = serviceRepository;
        this.mechanicRepository = mechanicRepository;
    }

    // ==========================================
    // CREATE APPOINTMENT - ADMIN
    // ==========================================

    @Transactional
    public Appointment createAppointment(Appointment appointment) {

        if (appointment == null ||
                appointment.getCustomer() == null ||
                appointment.getCustomer().getCustomerId() == null ||
                appointment.getVehicle() == null ||
                appointment.getVehicle().getVehicleId() == null ||
                appointment.getService() == null ||
                appointment.getService().getServiceId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Customer, vehicle and service are required"
            );
        }

        Long customerId = appointment.getCustomer().getCustomerId();
        Long vehicleId = appointment.getVehicle().getVehicleId();
        Long serviceId = appointment.getService().getServiceId();

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer not found"
                ));

        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Vehicle not found"
                ));

        validateVehicleOwnership(vehicle, customerId);

        com.autocare.backend.entity.Service selectedService =
                serviceRepository.findById(serviceId)
                        .filter(service ->
                                Boolean.TRUE.equals(service.getActive()))
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Active service not found"
                        ));

        validateAppointmentDate(appointment.getAppointmentDate());
        validateAppointmentTime(
                appointment.getAppointmentDate(),
                appointment.getAppointmentTime()
        );

        appointment.setCustomer(customer);
        appointment.setVehicle(vehicle);
        appointment.setService(selectedService);

        // Mechanic is assigned separately by Admin.
        appointment.setMechanic(null);

        // Every new appointment requires Admin approval.
        appointment.setStatus("REQUESTED");

        return appointmentRepository.save(appointment);
    }

    // ==========================================
    // CREATE APPOINTMENT - CUSTOMER
    // ==========================================

    @Transactional
    public Appointment createAppointmentForCustomer(
            Appointment appointment,
            String email) {

        if (appointment == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Appointment details are required"
            );
        }

        Customer customer = customerRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found. Please contact admin."
                ));

        // Never trust customer information from the request.
        appointment.setCustomer(customer);

        return createAppointment(appointment);
    }

    // ==========================================
    // GET ALL APPOINTMENTS - ADMIN
    // ==========================================

    public List<Appointment> getAllAppointments() {
        return appointmentRepository.findAll();
    }

    // ==========================================
    // GET APPOINTMENT BY ID - ADMIN
    // ==========================================

    public Appointment getAppointmentById(Long id) {

        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Appointment not found"
                ));
    }

    // ==========================================
    // GET APPOINTMENTS BY CUSTOMER - ADMIN
    // ==========================================

    public List<Appointment> getAppointmentsByCustomer(Long customerId) {

        return appointmentRepository.findByCustomerCustomerId(customerId);
    }

    // ==========================================
    // GET MY APPOINTMENTS - CUSTOMER
    // ==========================================

    public List<Appointment> getMyAppointments(String email) {

        Customer customer = customerRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found"
                ));

        return appointmentRepository.findByCustomerCustomerId(
                customer.getCustomerId()
        );
    }

    // ==========================================
    // GET MY APPOINTMENT - CUSTOMER
    // ==========================================

    public Appointment getMyAppointment(Long id, String email) {

        Appointment appointment = getAppointmentById(id);

        if (appointment.getCustomer() == null ||
                appointment.getCustomer().getEmail() == null ||
                !appointment.getCustomer().getEmail()
                        .equalsIgnoreCase(email)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access another customer's appointment"
            );
        }

        return appointment;
    }

    // ==========================================
    // CANCEL APPOINTMENT - CUSTOMER
    // ==========================================

    @Transactional
    public Appointment cancelMyAppointment(Long id, String email) {

        Appointment appointment = getMyAppointment(id, email);

        String status = appointment.getStatus() == null
                ? ""
                : appointment.getStatus().trim().toUpperCase();

        if (!status.equals("REQUESTED") &&
                !status.equals("CONFIRMED")) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only REQUESTED or CONFIRMED appointments can be cancelled"
            );
        }

        appointment.setStatus("CANCELLED");

        return appointmentRepository.save(appointment);
    }

    // ==========================================
    // GET APPOINTMENTS BY VEHICLE - ADMIN
    // ==========================================

    public List<Appointment> getAppointmentsByVehicle(Long vehicleId) {

        return appointmentRepository.findByVehicleVehicleId(vehicleId);
    }

    // ==========================================
    // GET APPOINTMENTS BY STATUS - ADMIN
    // ==========================================

    public List<Appointment> getAppointmentsByStatus(String status) {

        if (status == null || status.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Appointment status cannot be empty"
            );
        }

        return appointmentRepository.findByStatus(
                status.trim().toUpperCase()
        );
    }

    // ==========================================
    // ASSIGN MECHANIC - ADMIN
    // ==========================================

    @Transactional
    public Appointment assignMechanic(
            Long appointmentId,
            Long mechanicId) {

        Appointment appointment = getAppointmentById(appointmentId);

        if (!"CONFIRMED".equalsIgnoreCase(appointment.getStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Approve the appointment before assigning a mechanic"
            );
        }

        Mechanic mechanic = mechanicRepository.findById(mechanicId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Mechanic not found"
                ));

        if (!mechanic.isActive()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot assign an inactive mechanic"
            );
        }

        if (mechanic.getUser() == null ||
                !mechanic.getUser().isActive()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This mechanic does not have an active login account"
            );
        }

        Mechanic previousMechanic = appointment.getMechanic();

        appointment.setMechanic(mechanic);
        mechanic.setAvailable(false);
        mechanicRepository.save(mechanic);

        Appointment savedAppointment = appointmentRepository.save(appointment);

        // If this appointment was reassigned, refresh the previous mechanic's
        // availability using all their remaining confirmed/in-progress jobs.
        if (previousMechanic != null &&
                !previousMechanic.getMechanicId().equals(mechanic.getMechanicId())) {
            refreshMechanicAvailability(previousMechanic);
        }

        return savedAppointment;
    }

    // ==========================================
    // GET MY JOBS - MECHANIC
    // ==========================================

    public List<Appointment> getMyMechanicJobs(String email) {

        Mechanic mechanic = mechanicRepository
                .findByUserEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Mechanic profile not found"
                ));

        if (!mechanic.isActive()) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Mechanic account is inactive"
            );
        }

        return appointmentRepository.findByMechanicMechanicId(
                mechanic.getMechanicId()
        );
    }

    // ==========================================
    // UPDATE JOB STATUS - ASSIGNED MECHANIC
    // ==========================================

    @Transactional
    public Appointment updateMechanicJobStatus(
            Long appointmentId,
            String email,
            String status) {

        Appointment appointment = getAppointmentById(appointmentId);

        if (appointment.getMechanic() == null ||
                appointment.getMechanic().getUser() == null ||
                !appointment.getMechanic().getUser().getEmail()
                        .equalsIgnoreCase(email)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not assigned to this appointment"
            );
        }

        if (!appointment.getMechanic().isActive()) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your mechanic account is inactive"
            );
        }

        if (status == null || status.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Status cannot be empty"
            );
        }

        String newStatus = status.trim().toUpperCase();

        String currentStatus = appointment.getStatus() == null
                ? ""
                : appointment.getStatus().trim().toUpperCase();

        if (currentStatus.equals("CONFIRMED") &&
                newStatus.equals("IN_PROGRESS")) {

            appointment.setStatus("IN_PROGRESS");

        } else if (currentStatus.equals("IN_PROGRESS") &&
                newStatus.equals("COMPLETED")) {

            appointment.setStatus("COMPLETED");

        } else {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid job status transition from "
                            + currentStatus + " to " + newStatus
            );
        }

        return appointmentRepository.save(appointment);
    }

    // ==========================================
    // UPDATE APPOINTMENT STATUS - ADMIN
    // ==========================================

    @Transactional
    public Appointment updateAppointmentStatus(
            Long id,
            String status) {

        Appointment appointment = getAppointmentById(id);

        if (status == null || status.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Appointment status cannot be empty"
            );
        }

        String newStatus = status.trim().toUpperCase();

        String currentStatus = appointment.getStatus() == null
                ? ""
                : appointment.getStatus().trim().toUpperCase();

        if (!List.of("CONFIRMED", "REJECTED", "CANCELLED")
                .contains(newStatus)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Allowed statuses: CONFIRMED, REJECTED, CANCELLED"
            );
        }

        if (!currentStatus.equals("REQUESTED")) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only REQUESTED appointments can be updated"
            );
        }

        appointment.setStatus(newStatus);

        return appointmentRepository.save(appointment);
    }

    // ==========================================
    // DELETE APPOINTMENT - ADMIN
    // ==========================================

    @Transactional
    public void deleteAppointment(Long id) {

        Appointment appointment = getAppointmentById(id);

        appointmentRepository.delete(appointment);
    }

    // ==========================================
    // COMMON VEHICLE OWNERSHIP VALIDATION
    // ==========================================

    private void validateVehicleOwnership(
            Vehicle vehicle,
            Long customerId) {

        if (vehicle.getCustomer() == null ||
                vehicle.getCustomer().getCustomerId() == null ||
                !vehicle.getCustomer().getCustomerId().equals(customerId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This vehicle does not belong to this customer"
            );
        }
    }

    // ==========================================
    // VALIDATE APPOINTMENT DATE
    // ==========================================

    private void validateAppointmentDate(LocalDate appointmentDate) {

        if (appointmentDate == null ||
                appointmentDate.isBefore(LocalDate.now())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Appointment date cannot be in the past"
            );
        }
    }

    // ==========================================
    // VALIDATE APPOINTMENT TIME
    // ==========================================

    private void validateAppointmentTime(
            LocalDate appointmentDate,
            LocalTime appointmentTime) {

        if (appointmentTime == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Appointment time is required"
            );
        }

        if (appointmentDate.equals(LocalDate.now()) &&
                !appointmentTime.isAfter(LocalTime.now())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Appointment time must be in the future"
            );
        }
    }

    private void refreshMechanicAvailability(Mechanic mechanic) {
        boolean hasOpenJob = appointmentRepository
                .findByMechanicMechanicId(mechanic.getMechanicId())
                .stream()
                .anyMatch(item -> {
                    String status = item.getStatus() == null
                            ? ""
                            : item.getStatus().trim().toUpperCase();
                    return status.equals("CONFIRMED") ||
                            status.equals("IN_PROGRESS");
                });

        mechanic.setAvailable(!hasOpenJob);
        mechanicRepository.save(mechanic);
    }
}
