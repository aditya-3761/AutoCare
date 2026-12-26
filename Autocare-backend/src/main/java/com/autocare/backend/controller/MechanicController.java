
package com.autocare.backend.controller;

import com.autocare.backend.entity.Mechanic;
import com.autocare.backend.service.MechanicService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.autocare.backend.dto.MechanicCreateRequest;
import com.autocare.backend.dto.MechanicAccountRequest;

import java.util.List;

@RestController
@RequestMapping("/api/mechanics")
public class MechanicController {

    private final MechanicService mechanicService;

    public MechanicController(MechanicService mechanicService) {
        this.mechanicService = mechanicService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Mechanic addMechanic(
            @RequestBody MechanicCreateRequest request) {
        return mechanicService.addMechanic(request);
    }

    @PostMapping("/{id}/account")
    @PreAuthorize("hasRole('ADMIN')")
    public Mechanic createMechanicAccount(
            @PathVariable Long id,
            @RequestBody MechanicAccountRequest request) {
        return mechanicService.createMechanicAccount(id, request);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    public List<Mechanic> getAllMechanics() {
        return mechanicService.getAllMechanics();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public Mechanic getMechanicById(@PathVariable Long id) {
        return mechanicService.getMechanicById(id);
    }

    @GetMapping("/availability/{available}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    public List<Mechanic> getMechanicsByAvailability(
            @PathVariable boolean available) {
        return mechanicService.getMechanicsByAvailability(available);
    }

    @GetMapping("/specialization/{specialization}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    public List<Mechanic> getMechanicsBySpecialization(
            @PathVariable String specialization) {
        return mechanicService.getMechanicsBySpecialization(specialization);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Mechanic updateMechanic(
            @PathVariable Long id,
            @RequestBody Mechanic mechanic) {
        return mechanicService.updateMechanic(id, mechanic);
    }

    @PatchMapping("/{id}/availability")
    @PreAuthorize("hasRole('ADMIN')")
    public Mechanic updateAvailability(
            @PathVariable Long id,
            @RequestParam boolean available) {
        return mechanicService.updateAvailability(id, available);
    }

    @PatchMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public Mechanic deactivateMechanic(@PathVariable Long id) {
        return mechanicService.deactivateMechanic(id);
    }

    @PatchMapping("/{id}/reactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public Mechanic reactivateMechanic(@PathVariable Long id) {
        return mechanicService.reactivateMechanic(id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String deleteMechanic(@PathVariable Long id) {
        mechanicService.deleteMechanic(id);
        return "Mechanic deleted successfully";
    }
}
