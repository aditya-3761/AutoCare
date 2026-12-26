
package com.autocare.backend.controller;

import com.autocare.backend.entity.Invoice;
import com.autocare.backend.service.InvoiceService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    // Generate invoice - ADMIN only
    @PostMapping("/generate/{recordId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Invoice> generateInvoice(
            @PathVariable Long recordId,
            @RequestParam(defaultValue = "0.00") BigDecimal discount) {

        return new ResponseEntity<>(
                invoiceService.generateInvoice(recordId, discount),
                HttpStatus.CREATED
        );
    }

    // Get all invoices - ADMIN only
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Invoice>> getAllInvoices() {

        return ResponseEntity.ok(
                invoiceService.getAllInvoices()
        );
    }

    // Get invoice by ID - ADMIN only
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Invoice> getInvoiceById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                invoiceService.getInvoiceById(id)
        );
    }

    // Get invoice by service record ID - ADMIN only
    @GetMapping("/record/{recordId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Invoice> getInvoiceByRecordId(
            @PathVariable Long recordId) {

        return ResponseEntity.ok(
                invoiceService.getInvoiceByRecordId(recordId)
        );
    }

    // Get logged-in customer's invoices
    @GetMapping("/my-invoices")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<List<Invoice>> getMyInvoices(
            Authentication authentication) {

        return ResponseEntity.ok(
                invoiceService.getMyInvoices(authentication.getName())
        );
    }

    // Get a specific invoice belonging to logged-in customer
    @GetMapping("/my-invoices/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Invoice> getMyInvoiceById(
            @PathVariable Long id,
            Authentication authentication) {

        return ResponseEntity.ok(
                invoiceService.getMyInvoiceById(
                        id, authentication.getName())
        );
    }

    // Get customer's invoice using service record ID
    @GetMapping("/my-invoices/record/{recordId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Invoice> getMyInvoiceByRecordId(
            @PathVariable Long recordId,
            Authentication authentication) {

        return ResponseEntity.ok(
                invoiceService.getMyInvoiceByRecordId(
                        recordId, authentication.getName())
        );
    }
}
