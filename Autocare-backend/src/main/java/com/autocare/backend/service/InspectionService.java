
package com.autocare.backend.service;

import com.autocare.backend.entity.Inspection;
import com.autocare.backend.entity.ServiceRecord;
import com.autocare.backend.repository.InspectionRepository;
import com.autocare.backend.repository.ServiceRecordRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class InspectionService {

    private final InspectionRepository inspectionRepository;
    private final ServiceRecordRepository serviceRecordRepository;

    public InspectionService(
            InspectionRepository inspectionRepository,
            ServiceRecordRepository serviceRecordRepository) {

        this.inspectionRepository = inspectionRepository;
        this.serviceRecordRepository = serviceRecordRepository;
    }

    // Validate service record
    private ServiceRecord getServiceRecord(Long recordId) {

        return serviceRecordRepository.findById(recordId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Service record not found"));
    }

    // Prevent changes after service completion
    private void validateRecordStatus(ServiceRecord record) {

        if ("COMPLETED".equalsIgnoreCase(record.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot modify inspection of a completed service record");
        }
    }

    // Create inspection
    @Transactional
    public Inspection createInspection(
            Long recordId, Inspection inspection) {

        if (inspection == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Inspection details are required");
        }

        if (inspection.getVehicleCondition() == null ||
                inspection.getVehicleCondition().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Vehicle condition is required");
        }

        ServiceRecord record = getServiceRecord(recordId);

        validateRecordStatus(record);

        inspection.setInspectionId(null);
        inspection.setServiceRecord(record);
        inspection.setInspectionDate(null);
        inspection.setCreatedAt(null);
        inspection.setInspectionStatus("PENDING");

        return inspectionRepository.save(inspection);
    }

    // Get all inspections
    public List<Inspection> getAllInspections() {
        return inspectionRepository.findAll();
    }

    // Get inspection by ID
    public Inspection getInspectionById(Long id) {

        return inspectionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Inspection not found"));
    }

    // Get inspections by service record
    public List<Inspection> getInspectionsByRecordId(Long recordId) {

        getServiceRecord(recordId);

        return inspectionRepository
                .findByServiceRecordRecordId(recordId);
    }

    // Update inspection
    @Transactional
    public Inspection updateInspection(
            Long id, Inspection updatedInspection) {

        if (updatedInspection == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Inspection details are required");
        }

        Inspection existing = getInspectionById(id);

        validateRecordStatus(existing.getServiceRecord());

        if (updatedInspection.getVehicleCondition() == null ||
                updatedInspection.getVehicleCondition().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Vehicle condition is required");
        }

        existing.setVehicleCondition(
                updatedInspection.getVehicleCondition());

        existing.setProblemsFound(
                updatedInspection.getProblemsFound());

        existing.setRecommendedRepairs(
                updatedInspection.getRecommendedRepairs());

        // Only allow supported inspection statuses
        String status = updatedInspection.getInspectionStatus();

        if (status != null) {
            if (!status.equalsIgnoreCase("PENDING") &&
                    !status.equalsIgnoreCase("COMPLETED")) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Inspection status must be PENDING or COMPLETED");
            }

            existing.setInspectionStatus(status.toUpperCase());
        }

        return inspectionRepository.save(existing);
    }
}
