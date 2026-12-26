
package com.autocare.backend.controller;

import com.autocare.backend.dto.VehicleServiceHistoryDTO;
import com.autocare.backend.service.VehicleServiceHistoryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/vehicles")
public class VehicleServiceHistoryController {

    private final VehicleServiceHistoryService historyService;

    public VehicleServiceHistoryController(
            VehicleServiceHistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping("/{vehicleId}/service-history")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    public List<VehicleServiceHistoryDTO> getServiceHistory(
            @PathVariable Long vehicleId) {

        return historyService.getHistoryByVehicle(vehicleId);
    }
}
