
package com.autocare.backend.service;

import com.autocare.backend.dto.PaymentRequest;
import com.autocare.backend.entity.*;
import com.autocare.backend.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InvoicePaymentServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private ServiceRecordRepository serviceRecordRepository;

    @Mock
    private ServiceRecordItemRepository itemRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private AdditionalWorkRequestRepository additionalWorkRepository;

    private InvoiceService invoiceService;
    private PaymentService paymentService;

    private ServiceRecord completedRecord;
    private Invoice invoice;

    @BeforeEach
    void setUp() {

        invoiceService = new InvoiceService(
                invoiceRepository,
                serviceRecordRepository,
                itemRepository,
                additionalWorkRepository
        );

        paymentService = new PaymentService(
                paymentRepository,
                invoiceRepository
        );

        completedRecord = new ServiceRecord();
        completedRecord.setRecordId(10L);
        completedRecord.setStatus("COMPLETED");
        completedRecord.setLaborCost(100.0);

        Customer customer = new Customer();
        customer.setEmail("owner@example.com");

        Appointment appointment = new Appointment();
        appointment.setCustomer(customer);

        completedRecord.setAppointment(appointment);

        invoice = new Invoice();
        invoice.setInvoiceId(5L);
        invoice.setTotalAmount(new BigDecimal("100.00"));
        invoice.setStatus("ISSUED");
        invoice.setServiceRecord(completedRecord);
    }

    // ================= INVOICE TESTS =================

    @Test
    void generateInvoiceShouldCalculateLaborPartsDiscountAndTax() {

        ServiceRecordItem item = new ServiceRecordItem();
        item.setTotalPrice(new BigDecimal("50.00"));

        when(serviceRecordRepository.findById(10L))
                .thenReturn(Optional.of(completedRecord));

        when(invoiceRepository.existsByServiceRecordRecordId(10L))
                .thenReturn(false);

        when(itemRepository.findByServiceRecordRecordId(10L))
                .thenReturn(List.of(item));

        when(additionalWorkRepository.findByServiceRecordRecordId(10L))
                .thenReturn(List.of());

        when(invoiceRepository.save(any(Invoice.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Invoice result = invoiceService.generateInvoice(
                10L,
                new BigDecimal("10.00")
        );

        assertEquals(new BigDecimal("100.00"), result.getLaborAmount());
        assertEquals(new BigDecimal("50.00"), result.getPartsAmount());
        assertEquals(new BigDecimal("10.00"), result.getDiscountAmount());
        assertEquals(new BigDecimal("25.20"), result.getTaxAmount());
        assertEquals(new BigDecimal("165.20"), result.getTotalAmount());

        assertEquals("ISSUED", result.getStatus());

        verify(invoiceRepository).save(any(Invoice.class));
    }

    @Test
    void generateInvoiceShouldRejectMissingServiceRecord() {

        when(serviceRecordRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> invoiceService.generateInvoice(
                        99L,
                        BigDecimal.ZERO
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void generateInvoiceShouldRejectIncompleteServiceRecord() {

        completedRecord.setStatus("IN_PROGRESS");

        when(serviceRecordRepository.findById(10L))
                .thenReturn(Optional.of(completedRecord));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> invoiceService.generateInvoice(
                        10L,
                        BigDecimal.ZERO
                )
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void generateInvoiceShouldRejectDuplicateInvoice() {

        when(serviceRecordRepository.findById(10L))
                .thenReturn(Optional.of(completedRecord));

        when(invoiceRepository.existsByServiceRecordRecordId(10L))
                .thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> invoiceService.generateInvoice(
                        10L,
                        BigDecimal.ZERO
                )
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void generateInvoiceShouldRejectDiscountGreaterThanSubtotal() {

        when(serviceRecordRepository.findById(10L))
                .thenReturn(Optional.of(completedRecord));

        when(invoiceRepository.existsByServiceRecordRecordId(10L))
                .thenReturn(false);

        when(itemRepository.findByServiceRecordRecordId(10L))
                .thenReturn(List.of());

        when(additionalWorkRepository.findByServiceRecordRecordId(10L))
                .thenReturn(List.of());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> invoiceService.generateInvoice(
                        10L,
                        new BigDecimal("101.00")
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void getInvoiceByIdShouldRejectUnknownInvoice() {

        when(invoiceRepository.findById(404L))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> invoiceService.getInvoiceById(404L)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    // ================= PAYMENT TESTS =================

    private PaymentRequest paymentRequest(String amount, String method) {

        PaymentRequest request = new PaymentRequest();

        request.setAmount(new BigDecimal(amount));
        request.setPaymentMethod(method);

        return request;
    }

    // Common lookups only; no save() stubbing here.
    private void stubPaymentLookups() {

        // Initial invoice lookup in processPayment()
        when(invoiceRepository.findByIdForUpdate(5L))
                .thenReturn(Optional.of(invoice));

        // Invoice lookup inside calculateOutstanding()
        when(invoiceRepository.findById(5L))
                .thenReturn(Optional.of(invoice));

        // No previous successful payments
        when(paymentRepository.findByInvoiceInvoiceIdAndStatusIgnoreCase(
                5L, "SUCCESS"
        )).thenReturn(List.of());
    }

    @Test
    void addPaymentShouldMarkInvoicePartialWhenPartiallyPaid() {

        stubPaymentLookups();

        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Payment result = paymentService.addPayment(
                5L,
                paymentRequest("40.00", "UPI")
        );

        assertEquals("SUCCESS", result.getStatus());
        assertEquals("UPI", result.getPaymentMethod());
        assertEquals(new BigDecimal("40.00"), result.getAmount());

        assertEquals("PARTIAL", invoice.getStatus());

        verify(paymentRepository).save(any(Payment.class));
        verify(invoiceRepository).save(invoice);
    }

    @Test
    void addPaymentShouldMarkInvoicePaidWhenFullyPaid() {

        stubPaymentLookups();

        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Payment result = paymentService.addPayment(
                5L,
                paymentRequest("100.00", "CASH")
        );

        assertEquals("SUCCESS", result.getStatus());
        assertEquals("PAID", invoice.getStatus());

        verify(paymentRepository).save(any(Payment.class));
        verify(invoiceRepository).save(invoice);
    }

    @Test
    void addPaymentShouldRejectUnsupportedPaymentMethod() {

        when(invoiceRepository.findByIdForUpdate(5L))
                .thenReturn(Optional.of(invoice));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.addPayment(
                        5L,
                        paymentRequest("20.00", "CHEQUE")
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void addPaymentShouldRejectAmountGreaterThanOutstandingBalance() {

        stubPaymentLookups();

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.addPayment(
                        5L,
                        paymentRequest("120.00", "CARD")
                )
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void customerPaymentShouldRejectAnotherCustomersInvoice() {

        when(invoiceRepository.findByIdForUpdate(5L))
                .thenReturn(Optional.of(invoice));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.payMyInvoice(
                        5L,
                        paymentRequest("20.00", "UPI"),
                        "other@example.com"
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }
}
