
package com.autocare.backend.controller;

import com.autocare.backend.entity.Inspection;
import com.autocare.backend.service.InspectionService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inspections")
public class InspectionController {

    private final InspectionService inspectionService;

    public InspectionController(InspectionService inspectionService) {
        this.inspectionService = inspectionService;
    }

    // Create inspection - ADMIN or MECHANIC
    @PostMapping("/record/{recordId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public Inspection createInspection(
            @PathVariable Long recordId,
            @RequestBody Inspection inspection) {

        return inspectionService.createInspection(
                recordId, inspection);
    }

    // Get all inspections - ADMIN
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<Inspection> getAllInspections() {

        return inspectionService.getAllInspections();
    }

    // Get inspection by ID - ADMIN or MECHANIC
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public Inspection getInspectionById(
            @PathVariable Long id) {

        return inspectionService.getInspectionById(id);
    }

    // Get inspections by service record - ADMIN or MECHANIC
    @GetMapping("/record/{recordId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public List<Inspection> getInspectionsByRecordId(
            @PathVariable Long recordId) {

        return inspectionService.getInspectionsByRecordId(recordId);
    }

    // Update inspection - ADMIN or MECHANIC
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public Inspection updateInspection(
            @PathVariable Long id,
            @RequestBody Inspection inspection) {

        return inspectionService.updateInspection(id, inspection);
    }
}
