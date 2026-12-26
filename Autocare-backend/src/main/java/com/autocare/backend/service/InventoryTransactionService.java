
package com.autocare.backend.service;

import com.autocare.backend.entity.InventoryTransaction;
import com.autocare.backend.repository.InventoryTransactionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class InventoryTransactionService {

    private final InventoryTransactionRepository transactionRepository;

    public InventoryTransactionService(
            InventoryTransactionRepository transactionRepository) {

        this.transactionRepository = transactionRepository;
    }

    // Get all inventory transactions
    @Transactional(readOnly = true)
    public List<InventoryTransaction> getAllTransactions() {

        return transactionRepository.findAll();
    }

    // Get transaction by ID
    @Transactional(readOnly = true)
    public InventoryTransaction getTransactionById(Long id) {

        return transactionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Inventory transaction not found"
                ));
    }

    // Get transaction history for a particular part
    @Transactional(readOnly = true)
    public List<InventoryTransaction> getTransactionsByPart(
            Long partId) {

        return transactionRepository
                .findByPartPartIdOrderByCreatedAtDesc(partId);
    }

    // Get transactions by type
    @Transactional(readOnly = true)
    public List<InventoryTransaction> getTransactionsByType(
            String type) {

        if (type == null ||
                (!type.equalsIgnoreCase("STOCK_IN") &&
                        !type.equalsIgnoreCase("STOCK_OUT"))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Type must be STOCK_IN or STOCK_OUT"
            );
        }

        return transactionRepository
                .findByTransactionTypeIgnoreCaseOrderByCreatedAtDesc(
                        type.trim()
                );
    }
}
