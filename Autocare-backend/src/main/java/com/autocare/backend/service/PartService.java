
package com.autocare.backend.service;

import com.autocare.backend.entity.Part;
import com.autocare.backend.entity.InventoryTransaction;
import com.autocare.backend.entity.ServiceRecord;
import com.autocare.backend.entity.ServiceRecordItem;

import com.autocare.backend.repository.PartRepository;
import com.autocare.backend.repository.InventoryTransactionRepository;
import com.autocare.backend.repository.ServiceRecordRepository;
import com.autocare.backend.repository.ServiceRecordItemRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class PartService {

    private final PartRepository partRepository;
    private final InventoryTransactionRepository transactionRepository;
    private final ServiceRecordRepository serviceRecordRepository;
    private final ServiceRecordItemRepository serviceRecordItemRepository;

    public PartService(
            PartRepository partRepository,
            InventoryTransactionRepository transactionRepository,
            ServiceRecordRepository serviceRecordRepository,
            ServiceRecordItemRepository serviceRecordItemRepository) {

        this.partRepository = partRepository;
        this.transactionRepository = transactionRepository;
        this.serviceRecordRepository = serviceRecordRepository;
        this.serviceRecordItemRepository = serviceRecordItemRepository;
    }

    // ==========================================
    // VALIDATE PART
    // ==========================================

    private void validatePart(Part part) {

        if (part == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Part details are required");
        }

        if (part.getPartName() == null ||
                part.getPartName().trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Part name is required");
        }

        if (part.getQuantityInStock() == null ||
                part.getQuantityInStock() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Stock quantity cannot be negative or empty");
        }

        if (part.getReorderLevel() == null ||
                part.getReorderLevel() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Reorder level cannot be negative or empty");
        }

        if (part.getPurchasePrice() == null ||
                part.getPurchasePrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Purchase price cannot be negative or empty");
        }

        if (part.getSellingPrice() == null ||
                part.getSellingPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selling price cannot be negative or empty");
        }
    }

    // ==========================================
    // RECORD INVENTORY TRANSACTION
    // ==========================================

    private void recordTransaction(
            Part part,
            String type,
            Integer quantity,
            Integer previousStock,
            Integer newStock,
            String reason,
            String referenceType,
            Long referenceId) {

        InventoryTransaction transaction =
                new InventoryTransaction();

        transaction.setPart(part);
        transaction.setTransactionType(type);
        transaction.setQuantity(quantity);
        transaction.setPreviousStock(previousStock);
        transaction.setNewStock(newStock);
        transaction.setReason(reason);
        transaction.setReferenceType(referenceType);
        transaction.setReferenceId(referenceId);

        transactionRepository.save(transaction);
    }

    // ==========================================
    // ADD PART - ADMIN
    // ==========================================

    @Transactional
    public Part addPart(Part part) {

        validatePart(part);

        String partName = part.getPartName().trim();

        if (partRepository.existsByPartNameIgnoreCase(partName)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Part with this name already exists");
        }

        part.setPartName(partName);
        part.setActive(true);

        Part savedPart = partRepository.save(part);

        int openingStock = savedPart.getQuantityInStock();

        if (openingStock > 0) {
            recordTransaction(
                    savedPart,
                    "STOCK_IN",
                    openingStock,
                    0,
                    openingStock,
                    "Initial stock entry",
                    "PART_CREATION",
                    savedPart.getPartId());
        }

        return savedPart;
    }

    // ==========================================
    // GET ALL PARTS
    // ==========================================

    public List<Part> getAllParts() {
        return partRepository.findAll();
    }

    // ==========================================
    // GET PART BY ID
    // ==========================================

    public Part getPartById(Long id) {

        return partRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Part not found with ID: " + id));
    }

    // ==========================================
    // GET PARTS BY CATEGORY
    // ==========================================

    public List<Part> getPartsByCategory(String category) {

        if (category == null || category.trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Category is required");
        }

        return partRepository.findByCategoryIgnoreCase(
                category.trim());
    }

    // ==========================================
    // GET PARTS BY ACTIVE STATUS
    // ==========================================

    public List<Part> getPartsByActiveStatus(boolean active) {
        return partRepository.findByActive(active);
    }

    // ==========================================
    // GET LOW STOCK PARTS
    // ==========================================

    public List<Part> getLowStockParts() {

        return partRepository.findAll().stream()
                .filter(part ->
                        part.getQuantityInStock() != null &&
                                part.getReorderLevel() != null &&
                                part.getQuantityInStock() <= part.getReorderLevel())
                .toList();
    }

    // ==========================================
    // SEARCH PARTS
    // ==========================================

    public List<Part> searchParts(String name) {

        if (name == null || name.trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Part name is required");
        }

        return partRepository.findByPartNameContainingIgnoreCase(
                name.trim());
    }

    // ==========================================
    // UPDATE PART - ADMIN
    // ==========================================

    @Transactional
    public Part updatePart(Long id, Part updatedPart) {

        Part existingPart = getPartById(id);

        validatePart(updatedPart);

        String updatedName = updatedPart.getPartName().trim();

        if (!existingPart.getPartName().equalsIgnoreCase(updatedName) &&
                partRepository.existsByPartNameIgnoreCase(updatedName)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Part with this name already exists");
        }

        existingPart.setPartName(updatedName);
        existingPart.setDescription(updatedPart.getDescription());
        existingPart.setCategory(updatedPart.getCategory());
        existingPart.setReorderLevel(updatedPart.getReorderLevel());
        existingPart.setPurchasePrice(updatedPart.getPurchasePrice());
        existingPart.setSellingPrice(updatedPart.getSellingPrice());
        existingPart.setSupplierName(updatedPart.getSupplierName());
        existingPart.setActive(updatedPart.isActive());

        // Stock is changed only through stock operations.

        return partRepository.save(existingPart);
    }

    // ==========================================
    // ADD STOCK - ADMIN
    // ==========================================

    @Transactional
    public Part addStock(Long id, Integer quantity) {

        Part part = partRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Part not found"));

        if (quantity == null || quantity <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Stock quantity must be greater than zero");
        }

        int previousStock = part.getQuantityInStock();

        if (previousStock > Integer.MAX_VALUE - quantity) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Stock quantity exceeds the supported limit");
        }

        int newStock = previousStock + quantity;

        part.setQuantityInStock(newStock);
        Part savedPart = partRepository.save(part);

        recordTransaction(
                savedPart,
                "STOCK_IN",
                quantity,
                previousStock,
                newStock,
                "Manual stock addition",
                "MANUAL",
                null);

        return savedPart;
    }

    // ==========================================
    // REDUCE STOCK - ADMIN
    // ==========================================

    @Transactional
    public Part reduceStock(Long id, Integer quantity) {

        Part part = partRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Part not found"));

        if (quantity == null || quantity <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quantity must be greater than zero");
        }

        int previousStock = part.getQuantityInStock();

        if (previousStock < quantity) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Insufficient stock available");
        }

        int newStock = previousStock - quantity;

        part.setQuantityInStock(newStock);
        Part savedPart = partRepository.save(part);

        recordTransaction(
                savedPart,
                "STOCK_OUT",
                quantity,
                previousStock,
                newStock,
                "Manual stock reduction",
                "MANUAL",
                null);

        return savedPart;
    }

    // ==========================================
    // USE PART FOR SERVICE RECORD - MECHANIC
    // ==========================================

    @Transactional
    public ServiceRecordItem usePartForServiceRecord(
            Long recordId,
            Long partId,
            Integer quantity,
            String mechanicEmail) {

        if (recordId == null || partId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Service record ID and part ID are required");
        }

        if (quantity == null || quantity <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Part quantity must be greater than zero");
        }

        // Verify service record.
        ServiceRecord record = serviceRecordRepository.findById(recordId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Service record not found"));

        // Verify that the logged-in mechanic owns this job.
        if (record.getMechanic() == null ||
                record.getMechanic().getUser() == null ||
                !record.getMechanic().getUser()
                        .getEmail().equalsIgnoreCase(mechanicEmail)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not assigned to this service record");
        }

        if (!record.getMechanic().isActive() ||
                !record.getMechanic().getUser().isActive()) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Mechanic account is inactive");
        }

        if (!"IN_PROGRESS".equalsIgnoreCase(record.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Parts can only be used on IN_PROGRESS service records");
        }

        // Lock the part row to prevent concurrent stock deductions.
        Part part = partRepository.findByIdForUpdate(partId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Part not found"));

        if (!part.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This part is inactive and cannot be used");
        }

        // Prevent duplicate part usage for the same service record.
        if (serviceRecordItemRepository
                .existsByServiceRecordRecordIdAndPartPartId(
                        recordId, partId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This part has already been added to this service record");
        }

        int previousStock = part.getQuantityInStock();

        if (previousStock < quantity) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Insufficient stock. Available quantity: "
                            + previousStock);
        }

        BigDecimal unitPrice = part.getSellingPrice();

        if (unitPrice == null ||
                unitPrice.compareTo(BigDecimal.ZERO) < 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Part selling price is invalid");
        }

        BigDecimal totalPrice = unitPrice.multiply(
                BigDecimal.valueOf(quantity));

        // Create a historical service item.
        ServiceRecordItem item = new ServiceRecordItem();

        item.setServiceRecord(record);
        item.setPart(part);
        item.setItemName(part.getPartName());
        item.setDescription(part.getDescription());
        item.setQuantity(quantity);
        item.setUnitPrice(unitPrice);
        item.setTotalPrice(totalPrice);

        ServiceRecordItem savedItem =
                serviceRecordItemRepository.save(item);

        // Deduct inventory.
        int newStock = previousStock - quantity;

        part.setQuantityInStock(newStock);
        Part savedPart = partRepository.save(part);

        // Link stock deduction to the exact service item.
        recordTransaction(
                savedPart,
                "STOCK_OUT",
                quantity,
                previousStock,
                newStock,
                "Used for service record #" + recordId,
                "SERVICE_RECORD_ITEM",
                savedItem.getItemId());

        return savedItem;
    }

    // ==========================================
    // DELETE PART - ADMIN
    // ==========================================

    @Transactional
    public void deletePart(Long id) {

        Part part = getPartById(id);

        try {
            partRepository.delete(part);
            partRepository.flush();

        } catch (org.springframework.dao.DataIntegrityViolationException ex) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete this part because it is linked to records");
        }
    }
}
