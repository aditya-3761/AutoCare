
package com.autocare.backend.service;

import com.autocare.backend.dto.PaymentRequest;
import com.autocare.backend.entity.Invoice;
import com.autocare.backend.entity.Payment;

import com.autocare.backend.repository.InvoiceRepository;
import com.autocare.backend.repository.PaymentRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;

    public PaymentService(
            PaymentRepository paymentRepository,
            InvoiceRepository invoiceRepository) {

        this.paymentRepository = paymentRepository;
        this.invoiceRepository = invoiceRepository;
    }

    // ADMIN: Add payment
    @Transactional
    public Payment addPayment(Long invoiceId, PaymentRequest request) {

        return processPayment(invoiceId, request, null);
    }

    // CUSTOMER: Pay own invoice
    @Transactional
    public Payment payMyInvoice(
            Long invoiceId,
            PaymentRequest request,
            String email) {

        return processPayment(invoiceId, request, email);
    }

    // Common payment processing
    @Transactional
    private Payment processPayment(
            Long invoiceId,
            PaymentRequest request,
            String customerEmail) {

        // Lock invoice to prevent simultaneous payment updates.
        Invoice invoice = invoiceRepository.findByIdForUpdate(invoiceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Invoice not found"
                ));

        if (customerEmail != null) {
            validateOwnership(invoice, customerEmail);
        }

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment details are required"
            );
        }

        if (request.getAmount() == null ||
                request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment amount must be greater than zero"
            );
        }

        if (request.getPaymentMethod() == null ||
                request.getPaymentMethod().trim().isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment method is required"
            );
        }

        String method = request.getPaymentMethod()
                .trim()
                .toUpperCase();

        if (!method.equals("CASH") &&
                !method.equals("UPI") &&
                !method.equals("CARD") &&
                !method.equals("BANK_TRANSFER")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Allowed methods: CASH, UPI, CARD, BANK_TRANSFER"
            );
        }

        if ("PAID".equalsIgnoreCase(invoice.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This invoice is already fully paid"
            );
        }

        if (invoice.getTotalAmount() == null ||
                invoice.getTotalAmount().compareTo(BigDecimal.ZERO) < 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invoice total amount is invalid"
            );
        }

        BigDecimal amount = request.getAmount()
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal outstanding = calculateOutstanding(invoice.getInvoiceId());

        if (amount.compareTo(outstanding) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment exceeds outstanding balance: " + outstanding
            );
        }

        // Create simulated successful payment.
        Payment payment = new Payment();

        payment.setInvoice(invoice);
        payment.setAmount(amount);
        payment.setPaymentMethod(method);

        payment.setTransactionReference(
                "TXN-" + UUID.randomUUID()
                        .toString()
                        .substring(0, 12)
                        .toUpperCase()
        );

        payment.setStatus("SUCCESS");

        Payment savedPayment = paymentRepository.save(payment);

        // Recalculate balance after payment.
        BigDecimal remainingBalance = outstanding.subtract(amount)
                .setScale(2, RoundingMode.HALF_UP);

        if (remainingBalance.compareTo(BigDecimal.ZERO) == 0) {
            invoice.setStatus("PAID");
        } else {
            invoice.setStatus("PARTIAL");
        }

        invoiceRepository.save(invoice);

        return savedPayment;
    }

    // ADMIN: Get all payments
    @Transactional(readOnly = true)
    public List<Payment> getAllPayments() {

        return paymentRepository.findAll();
    }

    // ADMIN: Get payment by ID
    @Transactional(readOnly = true)
    public Payment getPaymentById(Long paymentId) {

        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"
                ));
    }

    // ADMIN: Get payment history for invoice
    @Transactional(readOnly = true)
    public List<Payment> getPaymentsByInvoice(Long invoiceId) {

        getInvoice(invoiceId);

        return paymentRepository.findByInvoiceInvoiceId(invoiceId);
    }

    // CUSTOMER: Get payment history for own invoice
    @Transactional(readOnly = true)
    public List<Payment> getMyPaymentsByInvoice(
            Long invoiceId,
            String email) {

        Invoice invoice = getInvoice(invoiceId);

        validateOwnership(invoice, email);

        return paymentRepository.findByInvoiceInvoiceId(invoiceId);
    }

    // ADMIN: Get outstanding balance
    @Transactional(readOnly = true)
    public BigDecimal getOutstandingBalance(Long invoiceId) {

        getInvoice(invoiceId);

        return calculateOutstanding(invoiceId);
    }

    // CUSTOMER: Get outstanding balance for own invoice
    @Transactional(readOnly = true)
    public BigDecimal getMyOutstandingBalance(
            Long invoiceId,
            String email) {

        Invoice invoice = getInvoice(invoiceId);

        validateOwnership(invoice, email);

        return calculateOutstanding(invoiceId);
    }

    // Calculate outstanding balance using successful payments only.
    private BigDecimal calculateOutstanding(Long invoiceId) {

        Invoice invoice = getInvoice(invoiceId);

        List<Payment> payments =
                paymentRepository.findByInvoiceInvoiceIdAndStatusIgnoreCase(
                        invoiceId,
                        "SUCCESS"
                );

        BigDecimal totalPaid = BigDecimal.ZERO;

        for (Payment payment : payments) {
            if (payment.getAmount() != null) {
                totalPaid = totalPaid.add(payment.getAmount());
            }
        }

        BigDecimal outstanding = invoice.getTotalAmount()
                .subtract(totalPaid);

        return outstanding.max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
    }

    // Find invoice
    private Invoice getInvoice(Long invoiceId) {

        return invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Invoice not found"
                ));
    }

    // Verify customer ownership
    private void validateOwnership(Invoice invoice, String email) {

        String ownerEmail = invoice.getServiceRecord()
                .getAppointment()
                .getCustomer()
                .getEmail();

        if (ownerEmail == null ||
                !ownerEmail.equalsIgnoreCase(email)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to access this invoice"
            );
        }
    }
}
