package com.autocare.backend.service;

import com.autocare.backend.entity.Appointment;
import com.autocare.backend.entity.Customer;
import com.autocare.backend.entity.Mechanic;
import com.autocare.backend.entity.ServiceRecord;
import com.autocare.backend.entity.AdditionalWorkRequest;

import com.autocare.backend.repository.AppointmentRepository;
import com.autocare.backend.repository.CustomerRepository;
import com.autocare.backend.repository.MechanicRepository;
import com.autocare.backend.repository.ServiceRecordRepository;
import com.autocare.backend.repository.AdditionalWorkRequestRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class ServiceRecordService {

    private final ServiceRecordRepository serviceRecordRepository;
    private final AppointmentRepository appointmentRepository;
    private final MechanicRepository mechanicRepository;
    private final CustomerRepository customerRepository;
    private final InvoiceService invoiceService;
    private final AdditionalWorkRequestRepository additionalWorkRepository;

    public ServiceRecordService(
            ServiceRecordRepository serviceRecordRepository,
            AppointmentRepository appointmentRepository,
            MechanicRepository mechanicRepository,
            CustomerRepository customerRepository,
            InvoiceService invoiceService,
            AdditionalWorkRequestRepository additionalWorkRepository) {

        this.serviceRecordRepository = serviceRecordRepository;
        this.appointmentRepository = appointmentRepository;
        this.mechanicRepository = mechanicRepository;
        this.customerRepository = customerRepository;
        this.invoiceService = invoiceService;
        this.additionalWorkRepository = additionalWorkRepository;
    }

    // ==========================================
    // CREATE SERVICE RECORD - ADMIN
    // ==========================================

    @Transactional
    public ServiceRecord createServiceRecord(ServiceRecord record) {

        if (record == null ||
                record.getAppointment() == null ||
                record.getAppointment().getAppointmentId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Appointment ID is required"
            );
        }

        if (record.getMechanic() == null ||
                record.getMechanic().getMechanicId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Mechanic ID is required"
            );
        }

        Long appointmentId =
                record.getAppointment().getAppointmentId();

        Long mechanicId =
                record.getMechanic().getMechanicId();

        Appointment appointment = appointmentRepository
                .findById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Appointment not found"
                ));

        Mechanic mechanic = mechanicRepository
                .findById(mechanicId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Mechanic not found"
                ));

        if (!"CONFIRMED".equalsIgnoreCase(appointment.getStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only confirmed appointments can generate service records"
            );
        }

        if (appointment.getMechanic() == null ||
                !appointment.getMechanic().getMechanicId()
                        .equals(mechanicId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Mechanic must be assigned to this appointment first"
            );
        }

        if (serviceRecordRepository
                .existsByAppointmentAppointmentId(appointmentId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Service record already exists for this appointment"
            );
        }

        // Availability is set to BUSY at assignment time. A mechanic who is
        // correctly assigned to this appointment must still be allowed to
        // create the service record, even though available is now false.
        if (!mechanic.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Mechanic is inactive"
            );
        }

        if (mechanic.getUser() == null ||
                !mechanic.getUser().isActive()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Mechanic login account is inactive"
            );
        }

        validateLaborCost(record.getLaborCost());

        // Set trusted database relationships.
        record.setAppointment(appointment);
        record.setMechanic(mechanic);

        // System controls initial job status and dates.
        record.setStatus("PENDING");
        record.setStartDate(LocalDate.now());
        record.setCompletionDate(null);
        record.setCreatedAt(null);

        ServiceRecord savedRecord =
                serviceRecordRepository.save(record);

        // Mechanic becomes unavailable while handling this job.
        mechanic.setAvailable(false);
        mechanicRepository.save(mechanic);

        return savedRecord;
    }

    // ==========================================
    // CREATE SERVICE RECORD - ASSIGNED MECHANIC
    // ==========================================

    @Transactional
    public ServiceRecord createServiceRecordForMechanic(
            ServiceRecord record,
            String email) {

        if (record == null ||
                record.getAppointment() == null ||
                record.getAppointment().getAppointmentId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Appointment ID is required"
            );
        }

        Appointment appointment = appointmentRepository
                .findById(record.getAppointment().getAppointmentId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Appointment not found"
                ));

        Mechanic mechanic = mechanicRepository
                .findByUserEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Mechanic profile not found"
                ));

        if (!mechanic.isActive() ||
                mechanic.getUser() == null ||
                !mechanic.getUser().isActive()) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Mechanic account is inactive"
            );
        }

        if (appointment.getMechanic() == null ||
                !appointment.getMechanic().getMechanicId()
                        .equals(mechanic.getMechanicId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not assigned to this appointment"
            );
        }

        // Never trust mechanic ID from the request.
        record.setMechanic(mechanic);

        return createServiceRecord(record);
    }

    // ==========================================
    // GET ALL SERVICE RECORDS - ADMIN
    // ==========================================

    public List<ServiceRecord> getAllServiceRecords() {

        return serviceRecordRepository.findAll();
    }

    // ==========================================
    // GET SERVICE RECORD BY ID - ADMIN
    // ==========================================

    public ServiceRecord getServiceRecordById(Long id) {

        return serviceRecordRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Service record not found"
                ));
    }

    // ==========================================
    // GET RECORDS BY STATUS - ADMIN
    // ==========================================

    public List<ServiceRecord> getRecordsByStatus(String status) {

        if (status == null || status.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Status cannot be empty"
            );
        }

        return serviceRecordRepository.findByStatus(
                status.trim().toUpperCase()
        );
    }

    // ==========================================
    // GET RECORDS BY MECHANIC - ADMIN
    // ==========================================

    public List<ServiceRecord> getRecordsByMechanic(Long mechanicId) {

        if (!mechanicRepository.existsById(mechanicId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Mechanic not found"
            );
        }

        return serviceRecordRepository
                .findByMechanicMechanicId(mechanicId);
    }

    // ==========================================
    // GET RECORDS BY APPOINTMENT - ADMIN
    // ==========================================

    public List<ServiceRecord> getRecordsByAppointment(
            Long appointmentId) {

        if (!appointmentRepository.existsById(appointmentId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Appointment not found"
            );
        }

        return serviceRecordRepository
                .findByAppointmentAppointmentId(appointmentId);
    }

    // ==========================================
    // CUSTOMER: GET OWN SERVICE HISTORY
    // ==========================================

    public List<ServiceRecord> getMyServiceHistory(String email) {

        Customer customer = customerRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found"
                ));

        return serviceRecordRepository
                .findByAppointmentCustomerCustomerId(
                        customer.getCustomerId()
                );
    }

    // ==========================================
    // CUSTOMER: GET OWN SERVICE RECORD
    // ==========================================

    public ServiceRecord getMyServiceRecord(
            Long id,
            String email) {

        ServiceRecord record = getServiceRecordById(id);

        if (record.getAppointment() == null ||
                record.getAppointment().getCustomer() == null ||
                record.getAppointment().getCustomer().getEmail() == null ||
                !record.getAppointment().getCustomer()
                        .getEmail().equalsIgnoreCase(email)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access another customer's service record"
            );
        }

        return record;
    }

    // ==========================================
    // MECHANIC: GET OWN SERVICE RECORDS
    // ==========================================

    public List<ServiceRecord> getMyServiceRecords(String email) {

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

        return serviceRecordRepository
                .findByMechanicMechanicId(mechanic.getMechanicId());
    }

    // ==========================================
    // UPDATE SERVICE RECORD STATUS
    // ==========================================

    @Transactional
    public ServiceRecord updateStatus(Long id, String status) {

        ServiceRecord record = getServiceRecordById(id);

        if (status == null || status.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Status cannot be empty"
            );
        }

        String newStatus = status.trim().toUpperCase();

        if (!List.of("PENDING", "IN_PROGRESS", "COMPLETED")
                .contains(newStatus)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Allowed statuses: PENDING, IN_PROGRESS, COMPLETED"
            );
        }

        String currentStatus = record.getStatus();

        if (currentStatus == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Current service status is missing"
            );
        }

        currentStatus = currentStatus.trim().toUpperCase();

        if (currentStatus.equals("COMPLETED")) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Completed service records cannot be modified"
            );
        }

        if (currentStatus.equals(newStatus)) {
            return record;
        }

        if (!currentStatus.equals("PENDING") &&
                !currentStatus.equals("IN_PROGRESS")) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid current service record status"
            );
        }

        if (newStatus.equals("PENDING")) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A service record cannot be moved back to PENDING"
            );
        }

        Appointment appointment = record.getAppointment();

        if (appointment == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Service record has no linked appointment"
            );
        }

        Mechanic mechanic = record.getMechanic();

        if (mechanic == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Service record has no assigned mechanic"
            );
        }

        if (newStatus.equals("IN_PROGRESS")) {

            if (!currentStatus.equals("PENDING")) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Only PENDING records can move to IN_PROGRESS"
                );
            }

            if (!"CONFIRMED".equalsIgnoreCase(appointment.getStatus())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Appointment must be CONFIRMED before work starts"
                );
            }

            // Synchronize appointment with service record.
            appointment.setStatus("IN_PROGRESS");
            appointmentRepository.save(appointment);
        }

        if (newStatus.equals("COMPLETED")) {

            if (!currentStatus.equals("IN_PROGRESS")) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Only IN_PROGRESS records can be completed"
                );
            }

            if (!"IN_PROGRESS".equalsIgnoreCase(appointment.getStatus())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Appointment must be IN_PROGRESS before completion"
                );
            }

            validateLaborCost(record.getLaborCost());

            if (additionalWorkRepository.existsByServiceRecordRecordIdAndStatusIn(
                    id, List.of("PENDING", "APPROVED"))) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Resolve all pending repair approvals and complete approved additional work before completing this service"
                );
            }

            record.setCompletionDate(LocalDate.now());

            // Appointment and service record complete together.
            appointment.setStatus("COMPLETED");
            appointmentRepository.save(appointment);

            // Recalculate availability from all assigned appointments.
            // A mechanic remains BUSY if another CONFIRMED/IN_PROGRESS job exists.
            refreshMechanicAvailability(mechanic);
        }

        record.setStatus(newStatus);

        // Save the completed service record before generating its invoice.
        ServiceRecord savedRecord = serviceRecordRepository.save(record);

        // Generate the invoice automatically when the service is completed.
        // The invoice is created in the same transaction as service completion.
        if ("COMPLETED".equals(newStatus)) {
            invoiceService.generateInvoice(
                    savedRecord.getRecordId(),
                    BigDecimal.ZERO
            );
        }

        return savedRecord;
    }

    // ==========================================
    // MECHANIC: UPDATE OWN RECORD STATUS
    // ==========================================

    @Transactional
    public ServiceRecord updateMyRecordStatus(
            Long id,
            String status,
            String email) {

        ServiceRecord record = getServiceRecordById(id);

        validateMechanicOwnership(record, email);

        return updateStatus(id, status);
    }

    // ==========================================
    // UPDATE SERVICE RECORD DETAILS - ADMIN
    // ==========================================

    @Transactional
    public ServiceRecord updateServiceRecord(
            Long id,
            ServiceRecord updatedRecord) {

        if (updatedRecord == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Updated service record details are required"
            );
        }

        ServiceRecord existingRecord = getServiceRecordById(id);

        if (existingRecord.getStatus() == null ||
                existingRecord.getStatus()
                        .equalsIgnoreCase("COMPLETED")) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Completed records cannot be edited"
            );
        }

        validateLaborCost(updatedRecord.getLaborCost());

        // Only editable fields are updated.
        existingRecord.setInspectionDetails(
                updatedRecord.getInspectionDetails()
        );

        existingRecord.setWorkDescription(
                updatedRecord.getWorkDescription()
        );

        existingRecord.setLaborCost(
                updatedRecord.getLaborCost()
        );

        return serviceRecordRepository.save(existingRecord);
    }

    // ==========================================
    // MECHANIC: UPDATE OWN RECORD DETAILS
    // ==========================================

    @Transactional
    public ServiceRecord updateMyServiceRecord(
            Long id,
            ServiceRecord updatedRecord,
            String email) {

        ServiceRecord existingRecord = getServiceRecordById(id);

        validateMechanicOwnership(existingRecord, email);

        return updateServiceRecord(id, updatedRecord);
    }

    // ==========================================
    // DELETE SERVICE RECORD - ADMIN
    // ==========================================

    @Transactional
    public void deleteServiceRecord(Long id) {

        ServiceRecord record = getServiceRecordById(id);

        String status = record.getStatus() == null
                ? ""
                : record.getStatus().trim().toUpperCase();

        // Do not delete work that has started or finished.
        if (status.equals("IN_PROGRESS") ||
                status.equals("COMPLETED")) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Started or completed service records cannot be deleted"
            );
        }

        Appointment appointment = record.getAppointment();
        Mechanic mechanic = record.getMechanic();

        if (appointment != null) {
            appointment.setStatus("CONFIRMED");
            appointmentRepository.save(appointment);
        }

        if (mechanic != null) {
            // The appointment remains assigned and CONFIRMED, so the mechanic
            // must remain BUSY until Admin reassigns/cancels that appointment.
            refreshMechanicAvailability(mechanic);
        }

        serviceRecordRepository.delete(record);
    }

    private void refreshMechanicAvailability(Mechanic mechanic) {
        if (mechanic == null) return;

        boolean hasOpenJob = appointmentRepository
                .findByMechanicMechanicId(mechanic.getMechanicId())
                .stream()
                .anyMatch(appointment -> {
                    String status = appointment.getStatus() == null
                            ? ""
                            : appointment.getStatus().trim().toUpperCase();
                    return status.equals("CONFIRMED")
                            || status.equals("IN_PROGRESS");
                });

        mechanic.setAvailable(!hasOpenJob);
        mechanicRepository.save(mechanic);
    }

    // ==========================================
    // ADDITIONAL WORK: MECHANIC CREATES REQUEST
    // ==========================================

    @Transactional
    public AdditionalWorkRequest createAdditionalWork(
            Long recordId,
            String workType,
            String title,
            String description,
            BigDecimal amount,
            String mechanicEmail) {

        ServiceRecord record = getServiceRecordById(recordId);
        validateMechanicOwnership(record, mechanicEmail);

        if (!"IN_PROGRESS".equalsIgnoreCase(record.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Additional work can only be suggested for an IN_PROGRESS service"
            );
        }

        if (title == null || title.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Repair or replacement title is required"
            );
        }

        String normalizedType = workType == null ? "" : workType.trim().toUpperCase();
        if (!List.of("REPAIR", "REPLACEMENT").contains(normalizedType)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Work type must be REPAIR or REPLACEMENT"
            );
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Estimated amount cannot be negative or empty"
            );
        }

        AdditionalWorkRequest request = new AdditionalWorkRequest();
        request.setServiceRecord(record);
        request.setWorkType(normalizedType);
        request.setTitle(title.trim());
        request.setDescription(description == null ? "" : description.trim());
        request.setAmount(amount.setScale(2, java.math.RoundingMode.HALF_UP));
        request.setStatus("PENDING");
        return additionalWorkRepository.save(request);
    }

    // ==========================================
    // ADDITIONAL WORK: GET OWN REQUESTS
    // ==========================================

    @Transactional(readOnly = true)
    public List<AdditionalWorkRequest> getMyAdditionalWork(
            String email, boolean mechanicView) {

        if (mechanicView) {
            Mechanic mechanic = mechanicRepository.findByUserEmailIgnoreCase(email)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Mechanic profile not found"
                    ));
            if (!mechanic.isActive()) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Mechanic account is inactive"
                );
            }
            return additionalWorkRepository
                    .findByServiceRecordMechanicMechanicId(mechanic.getMechanicId());
        }

        return additionalWorkRepository
                .findByServiceRecordAppointmentCustomerEmailIgnoreCase(email);
    }

    // ==========================================
    // ADDITIONAL WORK: CUSTOMER APPROVES / REJECTS
    // ==========================================

    @Transactional
    public AdditionalWorkRequest decideAdditionalWork(
            Long requestId, String decision, String customerEmail) {

        AdditionalWorkRequest request = additionalWorkRepository.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Additional work request not found"
                ));

        String ownerEmail = request.getServiceRecord().getAppointment()
                .getCustomer().getEmail();

        if (ownerEmail == null || !ownerEmail.equalsIgnoreCase(customerEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "You cannot respond to another customer's repair request"
            );
        }

        if (!"PENDING".equalsIgnoreCase(request.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This additional work request has already been decided"
            );
        }

        String normalized = decision == null ? "" : decision.trim().toUpperCase();
        if (!List.of("APPROVED", "REJECTED").contains(normalized)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Decision must be APPROVED or REJECTED"
            );
        }

        request.setStatus(normalized);
        request.setRespondedAt(LocalDateTime.now());
        return additionalWorkRepository.save(request);
    }

    // ==========================================
    // ADDITIONAL WORK: MECHANIC COMPLETES APPROVED WORK
    // ==========================================

    @Transactional
    public AdditionalWorkRequest completeAdditionalWork(
            Long requestId, String mechanicEmail) {

        AdditionalWorkRequest request = additionalWorkRepository.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Additional work request not found"
                ));

        validateMechanicOwnership(request.getServiceRecord(), mechanicEmail);

        if (!"APPROVED".equalsIgnoreCase(request.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Only customer-approved additional work can be completed"
            );
        }

        request.setStatus("COMPLETED");
        request.setCompletedAt(LocalDateTime.now());
        return additionalWorkRepository.save(request);
    }

    // ==========================================
    // COMMON MECHANIC OWNERSHIP VALIDATION
    // ==========================================

    private void validateMechanicOwnership(
            ServiceRecord record,
            String email) {

        if (record.getMechanic() == null ||
                record.getMechanic().getUser() == null ||
                !record.getMechanic().getUser()
                        .getEmail().equalsIgnoreCase(email)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not assigned to this service record"
            );
        }

        if (!record.getMechanic().isActive() ||
                !record.getMechanic().getUser().isActive()) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Mechanic account is inactive"
            );
        }
    }

    // ==========================================
    // VALIDATE LABOR COST
    // ==========================================

    private void validateLaborCost(Double laborCost) {

        if (laborCost != null && laborCost < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Labor cost cannot be negative"
            );
        }
    }
}
