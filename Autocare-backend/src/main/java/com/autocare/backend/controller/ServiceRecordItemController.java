
package com.autocare.backend.controller;

import com.autocare.backend.entity.ServiceRecordItem;
import com.autocare.backend.service.ServiceRecordItemService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/service-record-items")
public class ServiceRecordItemController {

    private final ServiceRecordItemService itemService;

    public ServiceRecordItemController(
            ServiceRecordItemService itemService) {
        this.itemService = itemService;
    }

    // Add item to service record
    @PostMapping("/record/{recordId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public ServiceRecordItem addItem(
            @PathVariable Long recordId,
            @RequestBody ServiceRecordItem item) {

        return itemService.addItem(recordId, item);
    }

    // Get all items
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<ServiceRecordItem> getAllItems() {
        return itemService.getAllItems();
    }

    // Get item by ID
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC', 'CUSTOMER')")
    public ServiceRecordItem getItemById(
            @PathVariable Long id) {

        return itemService.getItemById(id);
    }

    // Get items by service record
    @GetMapping("/record/{recordId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC', 'CUSTOMER')")
    public List<ServiceRecordItem> getItemsByRecordId(
            @PathVariable Long recordId) {

        return itemService.getItemsByRecordId(recordId);
    }

    // Search items by name
    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public List<ServiceRecordItem> searchItems(
            @RequestParam String name) {

        return itemService.searchItems(name);
    }

    // Update item
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public ServiceRecordItem updateItem(
            @PathVariable Long id,
            @RequestBody ServiceRecordItem item) {

        return itemService.updateItem(id, item);
    }

    // Delete item
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String deleteItem(@PathVariable Long id) {

        itemService.deleteItem(id);

        return "Service record item deleted successfully";
    }
}
