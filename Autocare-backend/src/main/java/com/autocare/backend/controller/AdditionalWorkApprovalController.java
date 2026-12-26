
package com.autocare.backend.controller;

import com.autocare.backend.entity.AdditionalWorkApproval;
import com.autocare.backend.service.AdditionalWorkApprovalService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/approvals")
public class AdditionalWorkApprovalController {

    private final AdditionalWorkApprovalService approvalService;

    public AdditionalWorkApprovalController(
            AdditionalWorkApprovalService approvalService) {

        this.approvalService = approvalService;
    }

    // Create additional work request
    @PostMapping("/record/{recordId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public AdditionalWorkApproval createRequest(
            @PathVariable Long recordId,
            @RequestBody AdditionalWorkApproval request) {

        return approvalService.createRequest(recordId, request);
    }

    // Get all requests - ADMIN
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<AdditionalWorkApproval> getAllRequests() {

        return approvalService.getAllRequests();
    }

    // Get request by ID - ADMIN or MECHANIC
    @GetMapping("/{approvalId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public AdditionalWorkApproval getRequestById(
            @PathVariable Long approvalId) {

        return approvalService.getRequestById(approvalId);
    }

    // Get requests by service record - ADMIN or MECHANIC
    @GetMapping("/record/{recordId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public List<AdditionalWorkApproval> getRequestsByRecord(
            @PathVariable Long recordId) {

        return approvalService.getRequestsByRecord(recordId);
    }

    // Customer approves or rejects their own request
    @PatchMapping("/{approvalId}/decision")
    @PreAuthorize("hasRole('CUSTOMER')")
    public AdditionalWorkApproval respondToRequest(
            @PathVariable Long approvalId,
            @RequestParam String decision,
            @RequestParam(required = false) String comments,
            Authentication authentication) {

        return approvalService.respondToRequest(
                approvalId,
                decision,
                comments,
                authentication.getName());
    }

    // Filter by status - ADMIN
    @GetMapping("/status/{status}")
    @PreAuthorize("hasRole('ADMIN')")
    public List<AdditionalWorkApproval> getRequestsByStatus(
            @PathVariable String status) {

        return approvalService.getRequestsByStatus(status);
    }
}
