
package com.autocare.backend.controller;

import com.autocare.backend.entity.ServiceCategory;
import com.autocare.backend.service.ServiceCategoryService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class ServiceCategoryController {

    private final ServiceCategoryService service;

    public ServiceCategoryController(ServiceCategoryService service) {
        this.service = service;
    }

    // ADD CATEGORY - ADMIN ONLY
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ServiceCategory> addCategory(
            @RequestBody ServiceCategory category) {

        return new ResponseEntity<>(
                service.addCategory(category),
                HttpStatus.CREATED
        );
    }

    // GET ALL CATEGORIES
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    public ResponseEntity<List<ServiceCategory>> getAllCategories() {
        return ResponseEntity.ok(service.getAllCategories());
    }

    // GET CATEGORY BY ID
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    public ResponseEntity<ServiceCategory> getCategoryById(
            @PathVariable Long id) {

        return ResponseEntity.ok(service.getCategoryById(id));
    }

    // UPDATE CATEGORY - ADMIN ONLY
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ServiceCategory> updateCategory(
            @PathVariable Long id,
            @RequestBody ServiceCategory category) {

        return ResponseEntity.ok(
                service.updateCategory(id, category)
        );
    }

    // DELETE CATEGORY - ADMIN ONLY
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> deleteCategory(
            @PathVariable Long id) {

        service.deleteCategory(id);

        return ResponseEntity.ok("Category deleted successfully");
    }
}
