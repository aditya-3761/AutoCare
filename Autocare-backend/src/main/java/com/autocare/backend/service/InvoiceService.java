
package com.autocare.backend.service;

import com.autocare.backend.entity.Invoice;
import com.autocare.backend.entity.ServiceRecord;
import com.autocare.backend.entity.ServiceRecordItem;

import com.autocare.backend.repository.InvoiceRepository;
import com.autocare.backend.repository.ServiceRecordItemRepository;
import com.autocare.backend.repository.ServiceRecordRepository;
import com.autocare.backend.repository.AdditionalWorkRequestRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final ServiceRecordRepository serviceRecordRepository;
    private final ServiceRecordItemRepository itemRepository;
    private final AdditionalWorkRequestRepository additionalWorkRepository;

    private static final BigDecimal TAX_RATE =
            new BigDecimal("0.18");

    public InvoiceService(
            InvoiceRepository invoiceRepository,
            ServiceRecordRepository serviceRecordRepository,
            ServiceRecordItemRepository itemRepository,
            AdditionalWorkRequestRepository additionalWorkRepository) {

        this.invoiceRepository = invoiceRepository;
        this.serviceRecordRepository = serviceRecordRepository;
        this.itemRepository = itemRepository;
        this.additionalWorkRepository = additionalWorkRepository;
    }

    // Generate invoice - ADMIN
    @Transactional
    public Invoice generateInvoice(
            Long recordId, BigDecimal discountAmount) {

        ServiceRecord record = serviceRecordRepository.findById(recordId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Service record not found"));

        if (!"COMPLETED".equalsIgnoreCase(record.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invoice can only be generated for completed service records");
        }

        if (invoiceRepository.existsByServiceRecordRecordId(recordId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invoice already exists for this service record");
        }

        if (discountAmount == null ||
                discountAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Discount cannot be negative or empty");
        }

        discountAmount = discountAmount.setScale(
                2, RoundingMode.HALF_UP);

        // Labor amount
        BigDecimal laborAmount = BigDecimal.valueOf(
                record.getLaborCost() == null
                        ? 0.0
                        : record.getLaborCost()
        ).setScale(2, RoundingMode.HALF_UP);

        // Parts amount
        List<ServiceRecordItem> items =
                itemRepository.findByServiceRecordRecordId(recordId);

        BigDecimal partsAmount = BigDecimal.ZERO;

        for (ServiceRecordItem item : items) {
            if (item.getTotalPrice() != null) {
                partsAmount = partsAmount.add(item.getTotalPrice());
            }
        }

        partsAmount = partsAmount.setScale(
                2, RoundingMode.HALF_UP);

        // Add customer-approved and mechanic-completed extra repairs/replacements
        // to labor/service charges. Pending, rejected and uncompleted work is excluded.
        BigDecimal additionalWorkAmount = additionalWorkRepository
                .findByServiceRecordRecordId(recordId)
                .stream()
                .filter(work -> "COMPLETED".equalsIgnoreCase(work.getStatus()))
                .map(work -> work.getAmount() == null ? BigDecimal.ZERO : work.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        laborAmount = laborAmount.add(additionalWorkAmount)
                .setScale(2, RoundingMode.HALF_UP);

        // Subtotal
        BigDecimal subtotal = laborAmount.add(partsAmount);

        if (discountAmount.compareTo(subtotal) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Discount cannot exceed invoice subtotal");
        }

        // Taxable amount
        BigDecimal taxableAmount = subtotal.subtract(discountAmount);

        // 18% tax
        BigDecimal taxAmount = taxableAmount
                .multiply(TAX_RATE)
                .setScale(2, RoundingMode.HALF_UP);

        // Final amount
        BigDecimal totalAmount = taxableAmount.add(taxAmount);

        // Create invoice
        Invoice invoice = new Invoice();

        invoice.setInvoiceNumber(
                "INV-" + UUID.randomUUID()
                        .toString()
                        .substring(0, 8)
                        .toUpperCase()
        );

        LocalDate invoiceDate = LocalDate.now();

        invoice.setServiceRecord(record);
        invoice.setInvoiceDate(invoiceDate);
        invoice.setDueDate(invoiceDate.plusDays(7));

        invoice.setLaborAmount(laborAmount);
        invoice.setPartsAmount(partsAmount);
        invoice.setDiscountAmount(discountAmount);
        invoice.setTaxAmount(taxAmount);
        invoice.setTotalAmount(totalAmount);

        invoice.setStatus("ISSUED");

        return invoiceRepository.save(invoice);
    }

    // Get all invoices - ADMIN
    @Transactional(readOnly = true)
    public List<Invoice> getAllInvoices() {
        return invoiceRepository.findAll();
    }

    // Get invoice by ID - ADMIN
    @Transactional(readOnly = true)
    public Invoice getInvoiceById(Long id) {

        return invoiceRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Invoice not found"));
    }

    // Get invoice by service record ID - ADMIN
    @Transactional(readOnly = true)
    public Invoice getInvoiceByRecordId(Long recordId) {

        return invoiceRepository.findByServiceRecordRecordId(recordId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Invoice not found for this service record"));
    }

    // Get all invoices of logged-in customer
    @Transactional(readOnly = true)
    public List<Invoice> getMyInvoices(String email) {

        return invoiceRepository
                .findByServiceRecordAppointmentCustomerEmailIgnoreCase(email);
    }

    // Get one invoice belonging to logged-in customer
    @Transactional(readOnly = true)
    public Invoice getMyInvoiceById(Long id, String email) {

        Invoice invoice = getInvoiceById(id);

        validateInvoiceOwnership(invoice, email);

        return invoice;
    }

    // Get invoice by record ID for logged-in customer
    @Transactional(readOnly = true)
    public Invoice getMyInvoiceByRecordId(
            Long recordId, String email) {

        Invoice invoice = getInvoiceByRecordId(recordId);

        validateInvoiceOwnership(invoice, email);

        return invoice;
    }

    // Check invoice ownership
    private void validateInvoiceOwnership(
            Invoice invoice, String email) {

        String customerEmail = invoice.getServiceRecord()
                .getAppointment()
                .getCustomer()
                .getEmail();

        if (customerEmail == null ||
                !customerEmail.equalsIgnoreCase(email)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to access this invoice");
        }
    }
}
