package com.autocare.backend.controller;

import com.autocare.backend.entity.Service;
import com.autocare.backend.service.ServiceCatalogService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/services")
public class ServiceController {
    private final ServiceCatalogService serviceCatalogService;

    public ServiceController(ServiceCatalogService serviceCatalogService) {
        this.serviceCatalogService = serviceCatalogService;
    }

    // Admin catalogue view
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<Service> getAllServices() {
        return serviceCatalogService.getAllServices();
    }

    // Customer-facing active catalogue
    @GetMapping("/available")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    public List<Service> getActiveServices() {
        return serviceCatalogService.getActiveServices();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Service createService(@RequestBody Service service) {
        return serviceCatalogService.createService(service);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    public Service getServiceById(@PathVariable Long id) {
        return serviceCatalogService.getServiceById(id);
    }

    @GetMapping("/available/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    public Service getActiveServiceById(@PathVariable Long id) {
        return serviceCatalogService.getActiveServiceById(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Service updateService(@PathVariable Long id, @RequestBody Service service) {
        return serviceCatalogService.updateService(id, service);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String deleteService(@PathVariable Long id) {
        serviceCatalogService.deleteService(id);
        return "Service deleted successfully";
    }
}
