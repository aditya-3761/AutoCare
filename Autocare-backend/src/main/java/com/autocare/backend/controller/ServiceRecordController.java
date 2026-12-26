
package com.autocare.backend.controller;

import com.autocare.backend.entity.AdditionalWorkRequest;
import com.autocare.backend.entity.ServiceRecord;
import com.autocare.backend.service.ServiceRecordService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/service-records")
public class ServiceRecordController {

    private final ServiceRecordService serviceRecordService;

    public ServiceRecordController(
            ServiceRecordService serviceRecordService) {

        this.serviceRecordService = serviceRecordService;
    }

    // ==========================================
    // CREATE SERVICE RECORD - ADMIN / MECHANIC
    // ==========================================

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public ResponseEntity<ServiceRecord> createServiceRecord(
            @RequestBody ServiceRecord record,
            Authentication authentication) {

        ServiceRecord savedRecord;

        boolean isAdmin = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
            savedRecord =
                    serviceRecordService.createServiceRecord(record);
        } else {
            savedRecord =
                    serviceRecordService.createServiceRecordForMechanic(
                            record,
                            authentication.getName());
        }

        return new ResponseEntity<>(
                savedRecord,
                HttpStatus.CREATED);
    }

    // ==========================================
    // GET ALL SERVICE RECORDS - ADMIN
    // ==========================================

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<ServiceRecord> getAllServiceRecords() {

        return serviceRecordService.getAllServiceRecords();
    }

    // ==========================================
    // GET SERVICE RECORD BY ID - ADMIN
    // ==========================================

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ServiceRecord getServiceRecordById(
            @PathVariable Long id) {

        return serviceRecordService.getServiceRecordById(id);
    }

    // ==========================================
    // CUSTOMER: GET OWN SERVICE HISTORY
    // ==========================================

    @GetMapping("/my-history")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<ServiceRecord> getMyServiceHistory(
            Authentication authentication) {

        return serviceRecordService.getMyServiceHistory(
                authentication.getName());
    }

    // ==========================================
    // CUSTOMER: GET OWN SERVICE RECORD
    // ==========================================

    @GetMapping("/my-history/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ServiceRecord getMyServiceRecord(
            @PathVariable Long id,
            Authentication authentication) {

        return serviceRecordService.getMyServiceRecord(
                id,
                authentication.getName());
    }

    // ==========================================
    // MECHANIC: GET OWN SERVICE RECORDS
    // ==========================================

    @GetMapping("/my-records")
    @PreAuthorize("hasRole('MECHANIC')")
    public List<ServiceRecord> getMyServiceRecords(
            Authentication authentication) {

        return serviceRecordService.getMyServiceRecords(
                authentication.getName());
    }

    // ==========================================
    // GET RECORDS BY STATUS - ADMIN
    // ==========================================

    @GetMapping("/status/{status}")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ServiceRecord> getRecordsByStatus(
            @PathVariable String status) {

        return serviceRecordService.getRecordsByStatus(status);
    }

    // ==========================================
    // GET RECORDS BY MECHANIC - ADMIN
    // ==========================================

    @GetMapping("/mechanic/{mechanicId}")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ServiceRecord> getRecordsByMechanic(
            @PathVariable Long mechanicId) {

        return serviceRecordService.getRecordsByMechanic(mechanicId);
    }

    // ==========================================
    // GET RECORDS BY APPOINTMENT - ADMIN
    // ==========================================

    @GetMapping("/appointment/{appointmentId}")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ServiceRecord> getRecordsByAppointment(
            @PathVariable Long appointmentId) {

        return serviceRecordService.getRecordsByAppointment(
                appointmentId);
    }

    // ==========================================
    // UPDATE RECORD DETAILS - ADMIN / MECHANIC
    // ==========================================

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public ServiceRecord updateServiceRecord(
            @PathVariable Long id,
            @RequestBody ServiceRecord record,
            Authentication authentication) {

        boolean isAdmin = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
            return serviceRecordService.updateServiceRecord(id, record);
        }

        return serviceRecordService.updateMyServiceRecord(
                id,
                record,
                authentication.getName());
    }

    // ==========================================
    // UPDATE RECORD STATUS - ADMIN / MECHANIC
    // ==========================================

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public ServiceRecord updateStatus(
            @PathVariable Long id,
            @RequestParam String status,
            Authentication authentication) {

        boolean isAdmin = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
            return serviceRecordService.updateStatus(id, status);
        }

        return serviceRecordService.updateMyRecordStatus(
                id,
                status,
                authentication.getName());
    }

    // ==========================================
    // MECHANIC: SUGGEST ADDITIONAL REPAIR / REPLACEMENT
    // ==========================================

    @PostMapping("/{recordId}/additional-work")
    @PreAuthorize("hasRole('MECHANIC')")
    public ResponseEntity<AdditionalWorkRequest> createAdditionalWork(
            @PathVariable Long recordId,
            @RequestBody Map<String, Object> request,
            Authentication authentication) {

        String workType = String.valueOf(request.get("workType"));
        String title = String.valueOf(request.get("title"));
        String description = String.valueOf(request.get("description"));

        BigDecimal amount = new BigDecimal(
                String.valueOf(request.get("amount"))
        );

        AdditionalWorkRequest savedRequest =
                serviceRecordService.createAdditionalWork(
                        recordId,
                        workType,
                        title,
                        description,
                        amount,
                        authentication.getName()
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(savedRequest);
    }

    // ==========================================
    // CUSTOMER / MECHANIC: GET OWN ADDITIONAL WORK
    // ==========================================

    @GetMapping("/my-additional-work")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'MECHANIC')")
    public List<AdditionalWorkRequest> getMyAdditionalWork(
            Authentication authentication) {

        boolean mechanicView = authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_MECHANIC"));

        return serviceRecordService.getMyAdditionalWork(
                authentication.getName(), mechanicView);
    }

    // ==========================================
    // CUSTOMER: APPROVE OR REJECT ADDITIONAL WORK
    // ==========================================

    @PatchMapping("/additional-work/{requestId}/decision")
    @PreAuthorize("hasRole('CUSTOMER')")
    public AdditionalWorkRequest decideAdditionalWork(
            @PathVariable Long requestId,
            @RequestBody Map<String, String> body,
            Authentication authentication) {

        return serviceRecordService.decideAdditionalWork(
                requestId,
                body.get("decision"),
                authentication.getName());
    }

    // ==========================================
    // MECHANIC: COMPLETE CUSTOMER-APPROVED ADDITIONAL WORK
    // ==========================================

    @PatchMapping("/additional-work/{requestId}/complete")
    @PreAuthorize("hasRole('MECHANIC')")
    public AdditionalWorkRequest completeAdditionalWork(
            @PathVariable Long requestId,
            Authentication authentication) {

        return serviceRecordService.completeAdditionalWork(
                requestId, authentication.getName());
    }

    // ==========================================
    // DELETE SERVICE RECORD - ADMIN
    // ==========================================

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> deleteServiceRecord(
            @PathVariable Long id) {

        serviceRecordService.deleteServiceRecord(id);

        return ResponseEntity.ok(
                "Service record deleted successfully");
    }
}
