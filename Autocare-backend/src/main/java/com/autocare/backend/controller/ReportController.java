
package com.autocare.backend.controller;

import com.autocare.backend.entity.Part;
import com.autocare.backend.entity.Payment;
import com.autocare.backend.entity.InventoryTransaction;
import com.autocare.backend.service.ReportService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasRole('ADMIN')")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    // Admin dashboard summary
    @GetMapping("/dashboard")
    public Map<String, Object> getDashboardReport() {

        return reportService.getDashboardReport();
    }

    // Low stock report
    @GetMapping("/inventory/low-stock")
    public List<Part> getLowStockReport() {

        return reportService.getLowStockReport();
    }

    // Out of stock report
    @GetMapping("/inventory/out-of-stock")
    public List<Part> getOutOfStockReport() {

        return reportService.getOutOfStockReport();
    }

    // Unpaid and partially paid invoice report
    @GetMapping("/invoices/outstanding")
    public List<Map<String, Object>> getOutstandingInvoiceReport() {

        return reportService.getOutstandingInvoiceReport();
    }

    // Latest 20 successful payments
    @GetMapping("/payments/recent")
    public List<Payment> getRecentPayments() {

        return reportService.getRecentPayments();
    }

    // Latest inventory transactions
    @GetMapping("/inventory/transactions")
    public List<InventoryTransaction> getRecentInventoryTransactions() {

        return reportService.getRecentInventoryTransactions();
    }
}
