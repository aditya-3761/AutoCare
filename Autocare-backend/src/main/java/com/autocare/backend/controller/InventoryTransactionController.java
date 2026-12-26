
package com.autocare.backend.controller;

import com.autocare.backend.entity.InventoryTransaction;
import com.autocare.backend.service.InventoryTransactionService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory/transactions")
@PreAuthorize("hasRole('ADMIN')")
public class InventoryTransactionController {

    private final InventoryTransactionService transactionService;

    public InventoryTransactionController(
            InventoryTransactionService transactionService) {

        this.transactionService = transactionService;
    }

    // Get all inventory transactions
    @GetMapping
    public List<InventoryTransaction> getAllTransactions() {

        return transactionService.getAllTransactions();
    }

    // Get transaction by ID
    @GetMapping("/{id}")
    public InventoryTransaction getTransactionById(
            @PathVariable Long id) {

        return transactionService.getTransactionById(id);
    }

    // Get transaction history for a particular part
    @GetMapping("/part/{partId}")
    public List<InventoryTransaction> getTransactionsByPart(
            @PathVariable Long partId) {

        return transactionService.getTransactionsByPart(partId);
    }

    // Get transactions by type: STOCK_IN or STOCK_OUT
    @GetMapping("/type/{type}")
    public List<InventoryTransaction> getTransactionsByType(
            @PathVariable String type) {

        return transactionService.getTransactionsByType(type);
    }
}
