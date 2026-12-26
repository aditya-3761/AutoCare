
package com.autocare.backend.controller;

import com.autocare.backend.entity.Part;
import com.autocare.backend.entity.ServiceRecordItem;
import com.autocare.backend.service.PartService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/parts")
public class PartController {

    private final PartService partService;

    public PartController(PartService partService) {
        this.partService = partService;
    }

    // ==========================================
    // ADD PART - ADMIN
    // ==========================================

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Part addPart(@RequestBody Part part) {
        return partService.addPart(part);
    }

    // ==========================================
    // GET ALL PARTS
    // ==========================================

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public List<Part> getAllParts() {
        return partService.getAllParts();
    }

    // ==========================================
    // GET PART BY ID
    // ==========================================

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public Part getPartById(@PathVariable Long id) {
        return partService.getPartById(id);
    }

    // ==========================================
    // GET PARTS BY CATEGORY
    // ==========================================

    @GetMapping("/category/{category}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public List<Part> getPartsByCategory(
            @PathVariable String category) {

        return partService.getPartsByCategory(category);
    }

    // ==========================================
    // GET PARTS BY ACTIVE STATUS - ADMIN
    // ==========================================

    @GetMapping("/active/{active}")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Part> getPartsByActiveStatus(
            @PathVariable boolean active) {

        return partService.getPartsByActiveStatus(active);
    }

    // ==========================================
    // GET LOW STOCK PARTS
    // ==========================================

    @GetMapping("/low-stock")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public List<Part> getLowStockParts() {
        return partService.getLowStockParts();
    }

    // ==========================================
    // SEARCH PARTS
    // ==========================================

    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public List<Part> searchParts(@RequestParam String name) {
        return partService.searchParts(name);
    }

    // ==========================================
    // UPDATE PART - ADMIN
    // ==========================================

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Part updatePart(
            @PathVariable Long id,
            @RequestBody Part part) {

        return partService.updatePart(id, part);
    }

    // ==========================================
    // ADD STOCK - ADMIN
    // ==========================================

    @PatchMapping("/{id}/add-stock")
    @PreAuthorize("hasRole('ADMIN')")
    public Part addStock(
            @PathVariable Long id,
            @RequestParam Integer quantity) {

        return partService.addStock(id, quantity);
    }

    // ==========================================
    // REDUCE STOCK - ADMIN
    // ==========================================

    @PatchMapping("/{id}/reduce-stock")
    @PreAuthorize("hasRole('ADMIN')")
    public Part reduceStock(
            @PathVariable Long id,
            @RequestParam Integer quantity) {

        return partService.reduceStock(id, quantity);
    }

    // ==========================================
    // USE PART FOR SERVICE RECORD - MECHANIC
    // ==========================================

    @PostMapping("/service-records/{recordId}/use")
    @PreAuthorize("hasRole('MECHANIC')")
    public ResponseEntity<ServiceRecordItem> usePartForServiceRecord(
            @PathVariable Long recordId,
            @RequestParam Long partId,
            @RequestParam Integer quantity,
            Authentication authentication) {

        ServiceRecordItem item =
                partService.usePartForServiceRecord(
                        recordId,
                        partId,
                        quantity,
                        authentication.getName());

        return ResponseEntity.status(HttpStatus.CREATED).body(item);
    }

    // ==========================================
    // DELETE PART - ADMIN
    // ==========================================

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String deletePart(@PathVariable Long id) {

        partService.deletePart(id);

        return "Part deleted successfully";
    }
}