
package com.autocare.backend.controller;

import com.autocare.backend.entity.Customer;
import com.autocare.backend.service.CustomerService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    // ADMIN: Create customer
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Customer> createCustomer(
            @RequestBody Customer customer) {

        return ResponseEntity.ok(
                customerService.createCustomer(customer));
    }

    // ADMIN: Get all customers
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Customer>> getAllCustomers() {

        return ResponseEntity.ok(
                customerService.getAllCustomers());
    }

    // ADMIN: Get customer by ID
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Customer> getCustomerById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                customerService.getCustomerById(id));
    }

    // ADMIN: Update customer
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Customer> updateCustomer(
            @PathVariable Long id,
            @RequestBody Customer customer) {

        return ResponseEntity.ok(
                customerService.updateCustomer(id, customer));
    }

    // ADMIN: Delete customer
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> deleteCustomer(
            @PathVariable Long id) {

        customerService.deleteCustomer(id);

        return ResponseEntity.ok(
                "Customer deleted successfully");
    }

    // CUSTOMER: Get own profile
    @GetMapping("/my-profile")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Customer> getMyProfile(
            Authentication authentication) {

        return ResponseEntity.ok(
                customerService.getMyProfile(
                        authentication.getName()));
    }

    // CUSTOMER: Update own profile
    @PutMapping("/my-profile")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Customer> updateMyProfile(
            @RequestBody Customer customer,
            Authentication authentication) {

        return ResponseEntity.ok(
                customerService.updateMyProfile(
                        authentication.getName(), customer));
    }
}
