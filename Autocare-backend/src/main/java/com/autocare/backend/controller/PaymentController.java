
package com.autocare.backend.controller;

import com.autocare.backend.dto.PaymentRequest;
import com.autocare.backend.entity.Payment;
import com.autocare.backend.service.PaymentService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // ==========================================
    // ADMIN APIs
    // ==========================================

    // ADMIN: Add payment
    @PostMapping("/invoice/{invoiceId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Payment> addPayment(
            @PathVariable Long invoiceId,
            @Valid @RequestBody PaymentRequest request) {

        return new ResponseEntity<>(
                paymentService.addPayment(invoiceId, request),
                HttpStatus.CREATED);
    }

    // ADMIN: Get all payments
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Payment>> getAllPayments() {

        return ResponseEntity.ok(
                paymentService.getAllPayments());
    }

    // ADMIN: Get payment by ID
    @GetMapping("/{paymentId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Payment> getPaymentById(
            @PathVariable Long paymentId) {

        return ResponseEntity.ok(
                paymentService.getPaymentById(paymentId));
    }

    // ADMIN: Get invoice payment history
    @GetMapping("/invoice/{invoiceId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Payment>> getPaymentsByInvoice(
            @PathVariable Long invoiceId) {

        return ResponseEntity.ok(
                paymentService.getPaymentsByInvoice(invoiceId));
    }

    // ADMIN: Get outstanding balance
    @GetMapping("/invoice/{invoiceId}/outstanding")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BigDecimal> getOutstandingBalance(
            @PathVariable Long invoiceId) {

        return ResponseEntity.ok(
                paymentService.getOutstandingBalance(invoiceId));
    }

    // ==========================================
    // CUSTOMER APIs
    // ==========================================

    // CUSTOMER: Pay own invoice
    @PostMapping("/my-invoice/{invoiceId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Payment> payMyInvoice(
            @PathVariable Long invoiceId,
            @Valid @RequestBody PaymentRequest request,
            Authentication authentication) {

        return new ResponseEntity<>(
                paymentService.payMyInvoice(
                        invoiceId,
                        request,
                        authentication.getName()),
                HttpStatus.CREATED);
    }

    // CUSTOMER: Get own invoice payment history
    @GetMapping("/my-invoice/{invoiceId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<List<Payment>> getMyPaymentsByInvoice(
            @PathVariable Long invoiceId,
            Authentication authentication) {

        return ResponseEntity.ok(
                paymentService.getMyPaymentsByInvoice(
                        invoiceId,
                        authentication.getName()));
    }

    // CUSTOMER: Get own outstanding balance
    @GetMapping("/my-invoice/{invoiceId}/outstanding")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<BigDecimal> getMyOutstandingBalance(
            @PathVariable Long invoiceId,
            Authentication authentication) {

        return ResponseEntity.ok(
                paymentService.getMyOutstandingBalance(
                        invoiceId,
                        authentication.getName()));
    }
}
