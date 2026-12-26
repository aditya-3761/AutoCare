
package com.autocare.backend.dto.dashboard;

import java.math.BigDecimal;

public class RevenueStatistics {

    private long totalInvoices;
    private long totalPayments;
    private BigDecimal totalRevenue;
    private BigDecimal pendingAmount;

    public RevenueStatistics() {
        this.totalRevenue = BigDecimal.ZERO;
        this.pendingAmount = BigDecimal.ZERO;
    }

    public long getTotalInvoices() {
        return totalInvoices;
    }

    public void setTotalInvoices(long totalInvoices) {
        this.totalInvoices = totalInvoices;
    }

    public long getTotalPayments() {
        return totalPayments;
    }

    public void setTotalPayments(long totalPayments) {
        this.totalPayments = totalPayments;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public void setTotalRevenue(BigDecimal totalRevenue) {
        this.totalRevenue = totalRevenue;
    }

    public BigDecimal getPendingAmount() {
        return pendingAmount;
    }

    public void setPendingAmount(BigDecimal pendingAmount) {
        this.pendingAmount = pendingAmount;
    }
}
