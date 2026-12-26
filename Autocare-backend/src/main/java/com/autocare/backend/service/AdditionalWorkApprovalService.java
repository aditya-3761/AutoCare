
package com.autocare.backend.service;

import com.autocare.backend.entity.AdditionalWorkApproval;
import com.autocare.backend.entity.ServiceRecord;
import com.autocare.backend.repository.AdditionalWorkApprovalRepository;
import com.autocare.backend.repository.ServiceRecordRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AdditionalWorkApprovalService {

    private final AdditionalWorkApprovalRepository approvalRepository;
    private final ServiceRecordRepository serviceRecordRepository;

    public AdditionalWorkApprovalService(
            AdditionalWorkApprovalRepository approvalRepository,
            ServiceRecordRepository serviceRecordRepository) {

        this.approvalRepository = approvalRepository;
        this.serviceRecordRepository = serviceRecordRepository;
    }

    private ServiceRecord getServiceRecord(Long recordId) {

        return serviceRecordRepository.findById(recordId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Service record not found"));
    }

    private AdditionalWorkApproval getApproval(Long approvalId) {

        return approvalRepository.findById(approvalId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Approval request not found"));
    }

    private void validateCustomerOwnership(
            ServiceRecord record, String email) {

        if (record.getAppointment() == null ||
                record.getAppointment().getCustomer() == null ||
                record.getAppointment().getCustomer().getEmail() == null ||
                email == null ||
                !record.getAppointment().getCustomer().getEmail()
                        .equalsIgnoreCase(email)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to access this approval request");
        }
    }

    // Create additional work approval request
    @Transactional
    public AdditionalWorkApproval createRequest(
            Long recordId, AdditionalWorkApproval request) {

        if (request == null ||
                request.getWorkDescription() == null ||
                request.getWorkDescription().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Work description is required");
        }

        if (request.getEstimatedCost() == null ||
                request.getEstimatedCost().compareTo(BigDecimal.ZERO) <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Estimated cost must be greater than zero");
        }

        ServiceRecord record = getServiceRecord(recordId);

        if ("COMPLETED".equalsIgnoreCase(record.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot request additional work for a completed service");
        }

        request.setApprovalId(null);
        request.setServiceRecord(record);
        request.setStatus("PENDING");
        request.setRequestedAt(null);
        request.setRespondedAt(null);
        request.setCustomerComments(null);

        return approvalRepository.save(request);
    }

    // Get all approval requests - ADMIN
    public List<AdditionalWorkApproval> getAllRequests() {
        return approvalRepository.findAll();
    }

    // Get requests by service record
    public List<AdditionalWorkApproval> getRequestsByRecord(
            Long recordId) {

        getServiceRecord(recordId);

        return approvalRepository.findByServiceRecordRecordId(recordId);
    }

    // Get approval request by ID
    public AdditionalWorkApproval getRequestById(Long approvalId) {
        return getApproval(approvalId);
    }

    // Customer approves or rejects a request
    @Transactional
    public AdditionalWorkApproval respondToRequest(
            Long approvalId,
            String decision,
            String comments,
            String email) {

        AdditionalWorkApproval request = getApproval(approvalId);

        validateCustomerOwnership(
                request.getServiceRecord(), email);

        if (!"PENDING".equalsIgnoreCase(request.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This approval request has already been processed");
        }

        if (decision == null ||
                (!decision.equalsIgnoreCase("APPROVED") &&
                        !decision.equalsIgnoreCase("REJECTED"))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Decision must be APPROVED or REJECTED");
        }

        request.setStatus(decision.toUpperCase());
        request.setCustomerComments(comments);
        request.setRespondedAt(LocalDateTime.now());

        return approvalRepository.save(request);
    }

    // Filter requests by status - ADMIN
    public List<AdditionalWorkApproval> getRequestsByStatus(
            String status) {

        if (status == null ||
                (!status.equalsIgnoreCase("PENDING") &&
                        !status.equalsIgnoreCase("APPROVED") &&
                        !status.equalsIgnoreCase("REJECTED"))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Status must be PENDING, APPROVED or REJECTED");
        }

        return approvalRepository.findByStatus(status.toUpperCase());
    }
}
