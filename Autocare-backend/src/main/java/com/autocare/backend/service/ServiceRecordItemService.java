
package com.autocare.backend.service;

import com.autocare.backend.entity.Part;
import com.autocare.backend.entity.ServiceRecord;
import com.autocare.backend.entity.ServiceRecordItem;
import com.autocare.backend.entity.InventoryTransaction;

import com.autocare.backend.repository.PartRepository;
import com.autocare.backend.repository.ServiceRecordItemRepository;
import com.autocare.backend.repository.ServiceRecordRepository;
import com.autocare.backend.repository.InventoryTransactionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ServiceRecordItemService {

    private final ServiceRecordItemRepository itemRepository;
    private final ServiceRecordRepository serviceRecordRepository;
    private final PartRepository partRepository;
    private final InventoryTransactionRepository transactionRepository;

    public ServiceRecordItemService(
            ServiceRecordItemRepository itemRepository,
            ServiceRecordRepository serviceRecordRepository,
            PartRepository partRepository,
            InventoryTransactionRepository transactionRepository) {

        this.itemRepository = itemRepository;
        this.serviceRecordRepository = serviceRecordRepository;
        this.partRepository = partRepository;
        this.transactionRepository = transactionRepository;
    }

    private void validateItem(ServiceRecordItem item) {

        if (item == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Item details are required");
        }

        if (item.getQuantity() == null || item.getQuantity() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quantity must be greater than zero");
        }
    }

    private void validateServiceRecord(ServiceRecord record) {

        if (record == null || record.getStatus() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Service record status is unavailable");
        }

        if (record.getStatus().equalsIgnoreCase("COMPLETED")) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Completed service records cannot be modified");
        }
    }

    private Part getPart(Long partId) {

        if (partId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Part ID is required");
        }

        Part part = partRepository.findById(partId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Part not found"));

        if (!part.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This part is inactive");
        }

        return part;
    }

    private void recordTransaction(
            Part part,
            String type,
            int quantity,
            int previousStock,
            int newStock,
            String reason,
            Long itemId) {

        InventoryTransaction transaction = new InventoryTransaction();

        transaction.setPart(part);
        transaction.setTransactionType(type);
        transaction.setQuantity(quantity);
        transaction.setPreviousStock(previousStock);
        transaction.setNewStock(newStock);
        transaction.setReason(reason);
        transaction.setReferenceType("SERVICE_RECORD_ITEM");
        transaction.setReferenceId(itemId);

        transactionRepository.save(transaction);
    }

    // Add item and deduct inventory stock
    @Transactional
    public ServiceRecordItem addItem(
            Long recordId, ServiceRecordItem item) {

        ServiceRecord record = serviceRecordRepository.findById(recordId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Service record not found"));

        validateServiceRecord(record);
        validateItem(item);

        Long partId = item.getPart() == null
                ? null : item.getPart().getPartId();

        Part part = getPart(partId);

        int previousStock = part.getQuantityInStock();

        if (previousStock < item.getQuantity()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Insufficient stock. Available: " + previousStock);
        }

        int newStock = previousStock - item.getQuantity();

        part.setQuantityInStock(newStock);
        partRepository.save(part);

        item.setServiceRecord(record);
        item.setPart(part);
        item.setItemName(part.getPartName());
        item.setUnitPrice(part.getSellingPrice());

        if (item.getDescription() == null ||
                item.getDescription().trim().isEmpty()) {
            item.setDescription(part.getDescription());
        }

        item.calculateTotalPrice();

        ServiceRecordItem savedItem = itemRepository.save(item);

        recordTransaction(
                part, "STOCK_OUT", item.getQuantity(),
                previousStock, newStock,
                "Part used in vehicle servicing",
                savedItem.getItemId());

        return savedItem;
    }

    public List<ServiceRecordItem> getAllItems() {
        return itemRepository.findAll();
    }

    public ServiceRecordItem getItemById(Long id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Service record item not found"));
    }

    public List<ServiceRecordItem> getItemsByRecordId(Long recordId) {

        if (!serviceRecordRepository.existsById(recordId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Service record not found");
        }

        return itemRepository.findByServiceRecordRecordId(recordId);
    }

    public List<ServiceRecordItem> searchItems(String itemName) {

        if (itemName == null || itemName.trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Item name is required");
        }

        return itemRepository
                .findByItemNameContainingIgnoreCase(itemName.trim());
    }

    // Update item and adjust inventory
    @Transactional
    public ServiceRecordItem updateItem(
            Long id, ServiceRecordItem updatedItem) {

        ServiceRecordItem existingItem = getItemById(id);

        validateServiceRecord(existingItem.getServiceRecord());
        validateItem(updatedItem);

        Long newPartId = updatedItem.getPart() == null
                ? null : updatedItem.getPart().getPartId();

        Part oldPart = existingItem.getPart();

        if (oldPart == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Existing item is not linked to inventory");
        }

        Part newPart = getPart(newPartId);

        int oldQuantity = existingItem.getQuantity();
        int newQuantity = updatedItem.getQuantity();

        if (oldPart.getPartId().equals(newPart.getPartId())) {

            int previousStock = oldPart.getQuantityInStock();
            int adjustedStock = previousStock + oldQuantity;

            if (adjustedStock < newQuantity) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Insufficient stock for updated quantity");
            }

            int finalStock = adjustedStock - newQuantity;

            oldPart.setQuantityInStock(finalStock);
            partRepository.save(oldPart);

            int difference = Math.abs(newQuantity - oldQuantity);

            if (difference > 0) {
                if (newQuantity > oldQuantity) {
                    recordTransaction(
                            oldPart, "STOCK_OUT", difference,
                            previousStock, finalStock,
                            "Additional part quantity used",
                            existingItem.getItemId());
                } else {
                    recordTransaction(
                            oldPart, "STOCK_IN", difference,
                            previousStock, finalStock,
                            "Part quantity reduced; stock restored",
                            existingItem.getItemId());
                }
            }

        } else {

            // Restore previous part
            int oldPreviousStock = oldPart.getQuantityInStock();
            int oldNewStock = oldPreviousStock + oldQuantity;

            oldPart.setQuantityInStock(oldNewStock);
            partRepository.save(oldPart);

            recordTransaction(
                    oldPart, "STOCK_IN", oldQuantity,
                    oldPreviousStock, oldNewStock,
                    "Previous part replaced in service record",
                    existingItem.getItemId());

            // Deduct new part
            int newPreviousStock = newPart.getQuantityInStock();

            if (newPreviousStock < newQuantity) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Insufficient stock for new part");
            }

            int newFinalStock = newPreviousStock - newQuantity;

            newPart.setQuantityInStock(newFinalStock);
            partRepository.save(newPart);

            recordTransaction(
                    newPart, "STOCK_OUT", newQuantity,
                    newPreviousStock, newFinalStock,
                    "Replacement part used in service record",
                    existingItem.getItemId());
        }

        existingItem.setPart(newPart);
        existingItem.setItemName(newPart.getPartName());
        existingItem.setDescription(updatedItem.getDescription());
        existingItem.setQuantity(newQuantity);
        existingItem.setUnitPrice(newPart.getSellingPrice());

        existingItem.calculateTotalPrice();

        return itemRepository.save(existingItem);
    }

    // Delete item and restore inventory
    @Transactional
    public void deleteItem(Long id) {

        ServiceRecordItem item = getItemById(id);

        validateServiceRecord(item.getServiceRecord());

        Part part = item.getPart();

        if (part != null) {

            int previousStock = part.getQuantityInStock();
            int newStock = previousStock + item.getQuantity();

            part.setQuantityInStock(newStock);
            partRepository.save(part);

            recordTransaction(
                    part, "STOCK_IN", item.getQuantity(),
                    previousStock, newStock,
                    "Stock restored after service item deletion",
                    item.getItemId());
        }

        itemRepository.delete(item);
    }
}
