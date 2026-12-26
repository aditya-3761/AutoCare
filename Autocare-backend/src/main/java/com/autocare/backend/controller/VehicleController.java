
package com.autocare.backend.controller;

import com.autocare.backend.entity.Vehicle;
import com.autocare.backend.service.VehicleService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

    private final VehicleService vehicleService;

    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @GetMapping("/my-vehicles")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<Vehicle> getMyVehicles(Authentication authentication) {
        return vehicleService.getMyVehicles(authentication.getName());
    }

    // ADMIN or CUSTOMER: Create vehicle
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    public Vehicle createVehicle(
            @RequestBody Vehicle vehicle,
            Authentication authentication) {

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
            return vehicleService.createVehicle(vehicle);
        }

        return vehicleService.createVehicleForCustomer(
                vehicle, authentication.getName()
        );
    }

    // ADMIN: Get all vehicles
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<Vehicle> getAllVehicles() {
        return vehicleService.getAllVehicles();
    }

    // ADMIN or owning CUSTOMER: Get vehicle by ID
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    public Vehicle getVehicleById(
            @PathVariable Long id,
            Authentication authentication) {

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
            return vehicleService.getVehicleById(id);
        }

        return vehicleService.getVehicleByIdForCustomer(
                id, authentication.getName()
        );
    }

    // ADMIN or owning CUSTOMER: Update vehicle
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    public Vehicle updateVehicle(
            @PathVariable Long id,
            @RequestBody Vehicle vehicle,
            Authentication authentication) {

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
            return vehicleService.updateVehicle(id, vehicle);
        }

        return vehicleService.updateVehicleForCustomer(
                id, vehicle, authentication.getName()
        );
    }

    // ADMIN or owning CUSTOMER: Delete vehicle
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    public String deleteVehicle(
            @PathVariable Long id,
            Authentication authentication) {

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
            vehicleService.deleteVehicle(id);
        } else {
            vehicleService.deleteVehicleForCustomer(
                    id, authentication.getName()
            );
        }

        return "Vehicle deleted successfully";
    }
}
