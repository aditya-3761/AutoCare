
package com.autocare.backend.controller;

import com.autocare.backend.dto.dashboard.*;
import com.autocare.backend.service.DashboardService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
@PreAuthorize("hasRole('ADMIN')")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    // Overall dashboard
    @GetMapping("/summary")
    public DashboardSummary getDashboardSummary() {
        return dashboardService.getDashboardSummary();
    }

    // Appointment report
    @GetMapping("/appointments")
    public AppointmentStatistics getAppointmentStatistics() {
        return dashboardService.getAppointmentStatistics();
    }

    // Revenue report
    @GetMapping("/revenue")
    public RevenueStatistics getRevenueStatistics() {
        return dashboardService.getRevenueStatistics();
    }

    // Mechanic report
    @GetMapping("/mechanics")
    public MechanicStatistics getMechanicStatistics() {
        return dashboardService.getMechanicStatistics();
    }

    // Inventory report
    @GetMapping("/inventory")
    public java.util.Map<String, Object> getInventoryStatistics() {

        return java.util.Map.of(
                "totalParts", dashboardService.getTotalParts(),
                "lowStockParts", dashboardService.getLowStockCount()
        );
    }

    @GetMapping("/feedback")
    public java.util.Map<String, Object> getFeedbackStatistics() {

        return java.util.Map.of(
                "totalFeedback", dashboardService.getTotalFeedback(),
                "averageRating", dashboardService.getAverageFeedbackRating()
        );
    }
}
