
package com.autocare.backend.service;

import com.autocare.backend.entity.Invoice;
import com.autocare.backend.entity.Part;
import com.autocare.backend.repository.InvoiceRepository;
import com.autocare.backend.repository.InventoryTransactionRepository;
import com.autocare.backend.repository.PartRepository;
import com.autocare.backend.repository.PaymentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    private final PartRepository partRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final InventoryTransactionRepository transactionRepository;

    public ReportService(
            PartRepository partRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            InventoryTransactionRepository transactionRepository) {

        this.partRepository = partRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.transactionRepository = transactionRepository;
    }

    // ==========================================
    // ADMIN DASHBOARD SUMMARY
    // ==========================================

    @Transactional(readOnly = true)
    public Map<String, Object> getDashboardReport() {

        Map<String, Object> report = new LinkedHashMap<>();

        List<Part> parts = partRepository.findAll();
        List<Invoice> invoices = invoiceRepository.findAll();

        long totalUnits = 0;
        long activeParts = 0;

        BigDecimal inventoryValue = BigDecimal.ZERO;

        for (Part part : parts) {

            if (part.isActive()) {
                activeParts++;
            }

            int quantity = part.getQuantityInStock() == null
                    ? 0 : part.getQuantityInStock();

            totalUnits += quantity;

            if (part.getPurchasePrice() != null) {

                BigDecimal partValue = part.getPurchasePrice()
                        .multiply(BigDecimal.valueOf(quantity));

                inventoryValue = inventoryValue.add(partValue);
            }
        }

        long paidInvoices = 0;
        long partialInvoices = 0;
        long unpaidInvoices = 0;

        BigDecimal invoiceValue = BigDecimal.ZERO;
        BigDecimal outstandingBalance = BigDecimal.ZERO;

        for (Invoice invoice : invoices) {

            BigDecimal total = invoice.getTotalAmount() == null
                    ? BigDecimal.ZERO : invoice.getTotalAmount();

            invoiceValue = invoiceValue.add(total);

            String status = invoice.getStatus() == null
                    ? "" : invoice.getStatus().toUpperCase();

            if (status.equals("PAID")) {
                paidInvoices++;
            } else if (status.equals("PARTIAL")) {
                partialInvoices++;
            } else if (status.equals("ISSUED")) {
                unpaidInvoices++;
            }

            BigDecimal paid = paymentRepository
                    .sumSuccessfulPaymentsByInvoice(
                            invoice.getInvoiceId()
                    );

            if (paid == null) {
                paid = BigDecimal.ZERO;
            }

            BigDecimal outstanding = total.subtract(paid);

            if (outstanding.compareTo(BigDecimal.ZERO) > 0) {
                outstandingBalance =
                        outstandingBalance.add(outstanding);
            }
        }

        BigDecimal totalRevenue = paymentRepository
                .sumAmountByStatus("SUCCESS");

        if (totalRevenue == null) {
            totalRevenue = BigDecimal.ZERO;
        }

        Long stockIn = transactionRepository
                .sumQuantityByTransactionType("STOCK_IN");

        Long stockOut = transactionRepository
                .sumQuantityByTransactionType("STOCK_OUT");

        report.put("totalParts", parts.size());
        report.put("activeParts", activeParts);
        report.put("totalStockUnits", totalUnits);

        report.put("inventoryPurchaseValue",
                round(inventoryValue));

        report.put("lowStockCount",
                partRepository.findLowStockParts().size());

        report.put("outOfStockCount",
                partRepository.findOutOfStockParts().size());

        report.put("totalInvoices", invoices.size());
        report.put("paidInvoices", paidInvoices);
        report.put("partialInvoices", partialInvoices);
        report.put("unpaidInvoices", unpaidInvoices);

        report.put("totalInvoiceValue", round(invoiceValue));
        report.put("totalRevenue", round(totalRevenue));
        report.put("outstandingBalance",
                round(outstandingBalance));

        report.put("stockInQuantity",
                stockIn == null ? 0L : stockIn);

        report.put("stockOutQuantity",
                stockOut == null ? 0L : stockOut);

        report.put("totalInventoryTransactions",
                transactionRepository.count());

        return report;
    }

    // ==========================================
    // LOW STOCK REPORT
    // ==========================================

    @Transactional(readOnly = true)
    public List<Part> getLowStockReport() {

        return partRepository.findLowStockParts();
    }

    // ==========================================
    // OUT OF STOCK REPORT
    // ==========================================

    @Transactional(readOnly = true)
    public List<Part> getOutOfStockReport() {

        return partRepository.findOutOfStockParts();
    }

    // ==========================================
    // OUTSTANDING INVOICE REPORT
    // ==========================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getOutstandingInvoiceReport() {

        List<Invoice> invoices = invoiceRepository.findAll();

        List<Map<String, Object>> result = new ArrayList<>();

        for (Invoice invoice : invoices) {

            BigDecimal total = invoice.getTotalAmount() == null
                    ? BigDecimal.ZERO : invoice.getTotalAmount();

            BigDecimal paid = paymentRepository
                    .sumSuccessfulPaymentsByInvoice(
                            invoice.getInvoiceId()
                    );

            if (paid == null) {
                paid = BigDecimal.ZERO;
            }

            BigDecimal outstanding = total.subtract(paid);

            if (outstanding.compareTo(BigDecimal.ZERO) > 0) {

                Map<String, Object> row = new LinkedHashMap<>();

                row.put("invoiceId", invoice.getInvoiceId());
                row.put("invoiceNumber", invoice.getInvoiceNumber());
                row.put("serviceRecordId",
                        invoice.getServiceRecord().getRecordId());

                row.put("invoiceDate", invoice.getInvoiceDate());
                row.put("dueDate", invoice.getDueDate());

                row.put("totalAmount", round(total));
                row.put("paidAmount", round(paid));
                row.put("outstandingAmount", round(outstanding));
                row.put("status", invoice.getStatus());

                result.add(row);
            }
        }

        return result;
    }

    // ==========================================
    // RECENT PAYMENT REPORT
    // ==========================================

    @Transactional(readOnly = true)
    public List<com.autocare.backend.entity.Payment>
    getRecentPayments() {

        return paymentRepository
                .findTop20ByStatusIgnoreCaseOrderByPaymentDateDesc(
                        "SUCCESS"
                );
    }

    // ==========================================
    // RECENT INVENTORY TRANSACTIONS
    // ==========================================

    @Transactional(readOnly = true)
    public List<com.autocare.backend.entity.InventoryTransaction>
    getRecentInventoryTransactions() {

        return transactionRepository
                .findAllByOrderByCreatedAtDesc();
    }

    // ==========================================
    // COMMON ROUNDING
    // ==========================================

    private BigDecimal round(BigDecimal value) {

        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
